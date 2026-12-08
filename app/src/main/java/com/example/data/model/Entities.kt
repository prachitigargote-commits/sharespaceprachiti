package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ── Domain Enums (stored as canonical uppercase strings in SQLite) ──────────────────────────────

enum class UserRole(val label: String) {
    USER("Member"),
    ADMIN("Admin"),
    SUPER_ADMIN("Super Admin");

    fun isAdminOrAbove(): Boolean = this == ADMIN || this == SUPER_ADMIN
    companion object {
        fun from(raw: String): UserRole = entries.firstOrNull { it.name == raw } ?: USER
    }
}

enum class SharingType(val label: String) {
    FREE("Free Sharing"),
    PAID("Paid Rental");

    companion object {
        fun from(raw: String): SharingType = entries.firstOrNull { it.name == raw } ?: PAID
    }
}

enum class RentalUnit(val label: String, val shortLabel: String, val unitMillis: Long) {
    HOURLY("Hourly", "hr", 3_600_000L),
    DAILY("Daily", "day", 86_400_000L),
    WEEKLY("Weekly", "wk", 7 * 86_400_000L),
    MONTHLY("Monthly", "mo", 30 * 86_400_000L);

    companion object {
        fun from(raw: String): RentalUnit = entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

enum class ItemCondition(val label: String) {
    LIKE_NEW("Like New"),
    EXCELLENT("Excellent"),
    GOOD("Good"),
    FAIR("Fair");

    companion object {
        fun from(raw: String): ItemCondition = entries.firstOrNull { it.name == raw } ?: GOOD
    }
}

enum class ListingStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    PENDING_REVIEW("Pending Review"),
    REJECTED("Rejected"),
    SUSPENDED("Suspended"),
    DELETED("Removed");

    companion object {
        fun from(raw: String): ListingStatus = entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class DeliveryMode(val label: String) {
    SELF_PICKUP("Self Pickup"),
    OWNER_DELIVERY("Owner Delivery"),
    ALT_PICKUP("Alternate Pickup Point"),
    ALT_RETURN("Alternate Return Point"),
    OWNER_COLLECTION("Owner Collection");

    companion object {
        fun from(raw: String): DeliveryMode = entries.firstOrNull { it.name == raw } ?: SELF_PICKUP
    }
}

/** Complete 13-stage booking lifecycle specified in SHARESPACE master prompt. */
enum class BookingStatus(val label: String, val stepOrder: Int) {
    REQUEST_SUBMITTED("Request Submitted", 1),
    AWAITING_OWNER_RESPONSE("Awaiting Owner Response", 2),
    NEGOTIATING("Negotiating", 3),
    ACCEPTED("Accepted", 4),
    CONFIRMED("Confirmed", 5),
    READY_FOR_PICKUP("Ready for Pickup", 6),
    PICKED_UP("Picked Up", 7),
    ACTIVE_RENTAL("Active Rental", 8),
    RETURN_PENDING("Return Pending", 9),
    RETURNED("Returned", 10),
    COMPLETED("Completed", 11),
    CANCELLED("Cancelled", -1),
    DISPUTED("Disputed", -2);

    fun blocksCalendar(): Boolean = this in setOf(
        CONFIRMED, READY_FOR_PICKUP, PICKED_UP, ACTIVE_RENTAL, RETURN_PENDING
    )

    fun revealsExactLocation(): Boolean = this in setOf(
        CONFIRMED, READY_FOR_PICKUP, PICKED_UP, ACTIVE_RENTAL, RETURN_PENDING, RETURNED, COMPLETED, DISPUTED
    )

    companion object {
        fun from(raw: String): BookingStatus = entries.firstOrNull { it.name == raw } ?: REQUEST_SUBMITTED
        val linearLifecycle = listOf(
            REQUEST_SUBMITTED,
            AWAITING_OWNER_RESPONSE,
            NEGOTIATING,
            ACCEPTED,
            CONFIRMED,
            READY_FOR_PICKUP,
            PICKED_UP,
            ACTIVE_RENTAL,
            RETURN_PENDING,
            RETURNED,
            COMPLETED
        )
    }
}

/** Payment statuses strictly distinguishing self-reported / direct payments from online verification. */
enum class PaymentStatus(val label: String, val isSelfReported: Boolean) {
    NOT_REQUIRED("Not Required", false),
    AWAITING_PAYMENT("Awaiting Payment", false),
    PAYMENT_ARRANGED_DIRECTLY("Payment Arranged Directly", true),
    PAID_MANUALLY_CONFIRMED("Paid — Manually Confirmed", true),
    REFUNDED("Refunded", true),
    PAYMENT_DISPUTED("Payment Disputed", true);

    companion object {
        fun from(raw: String): PaymentStatus = entries.firstOrNull { it.name == raw } ?: AWAITING_PAYMENT
    }
}

enum class OfferStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    REJECTED("Rejected"),
    COUNTERED("Countered"),
    SUPERSEDED("Superseded");

    companion object {
        fun from(raw: String): OfferStatus = entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class DisputeCategory(val label: String) {
    DAMAGED_ITEM("Damaged Item"),
    MISSING_ITEM("Missing Item"),
    LATE_RETURN("Late Return"),
    INCORRECT_CONDITION("Incorrect Item Condition"),
    PAYMENT_ISSUE("Payment Issue"),
    MISLEADING_LISTING("Misleading Listing"),
    MISCONDUCT("Misconduct");

    companion object {
        fun from(raw: String): DisputeCategory = entries.firstOrNull { it.name == raw } ?: INCORRECT_CONDITION
    }
}

enum class DisputeStatus(val label: String) {
    OPEN("Open"),
    UNDER_REVIEW("Under Review"),
    RESOLVED("Resolved"),
    DISMISSED("Dismissed");

    companion object {
        fun from(raw: String): DisputeStatus = entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class TicketPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    URGENT("Urgent");

    companion object {
        fun from(raw: String): TicketPriority = entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class TicketStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    WAITING_FOR_USER("Waiting for User"),
    RESOLVED("Resolved"),
    CLOSED("Closed");

    companion object {
        fun from(raw: String): TicketStatus = entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

// ── Room Relational Database Entities ───────────────────────────────────────────────────────────

@Entity(
    tableName = "profiles",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val passwordHash: String,
    val phone: String = "",
    val city: String = "Pune",
    val approxLocation: String = "Koregaon Park",
    val bio: String = "",
    val role: String = UserRole.USER.name,
    val emailVerified: Boolean = false,
    val phoneVerified: Boolean = false,
    val identityVerificationStatus: String = "UNVERIFIED", // UNVERIFIED | PENDING_FUTURE_KYC
    val isSuspended: Boolean = false,
    val suspensionReason: String = "",
    val rating: Double = 0.0,
    val reviewCount: Int = 0,
    val completedRentals: Int = 0,
    val avatarInitials: String = "",
    val resetCode: String? = null,
    val memberSince: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["slug"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slug: String,
    val name: String,
    val subcategoriesCsv: String,
    val description: String,
    val sortOrder: Int = 0,
    val isActive: Boolean = true
) {
    fun subcategories(): List<String> =
        subcategoriesCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(
    tableName = "listings",
    foreignKeys = [
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["ownerId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("ownerId"), Index("categoryId"), Index("city"), Index("status")]
)
data class ListingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: Long,
    val categoryId: Long,
    val subcategory: String,
    val itemName: String,
    val description: String,
    val brand: String,
    val condition: String = ItemCondition.EXCELLENT.name,
    val city: String = "Pune",
    val approxLocation: String,
    val exactPickupAddress: String,
    val exactReturnAddress: String,
    val latitude: Double = 18.5204,
    val longitude: Double = 73.8567,
    val sharingType: String = SharingType.PAID.name,
    val supportsHourly: Boolean = false,
    val supportsDaily: Boolean = true,
    val supportsWeekly: Boolean = false,
    val supportsMonthly: Boolean = false,
    val priceHourly: Int = 0,
    val priceDaily: Int = 0,
    val priceWeekly: Int = 0,
    val priceMonthly: Int = 0,
    val securityDeposit: Int = 0,
    val deliveryAvailable: Boolean = false,
    val deliveryCharge: Int = 0,
    val usageRules: String = "",
    val additionalInstructions: String = "",
    val imageKey: String = "photo_dslr",
    val extraImageUrisPipe: String = "", // Pipe-separated local gallery URIs or preset keys
    val status: String = ListingStatus.ACTIVE.name,
    val isAvailableNow: Boolean = true,
    val isFeatured: Boolean = false,
    val isTrending: Boolean = false,
    val viewCount: Int = 0,
    val moderationNote: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun supportedUnits(): List<RentalUnit> = buildList {
        if (supportsHourly) add(RentalUnit.HOURLY)
        if (supportsDaily) add(RentalUnit.DAILY)
        if (supportsWeekly) add(RentalUnit.WEEKLY)
        if (supportsMonthly) add(RentalUnit.MONTHLY)
        if (isEmpty()) add(RentalUnit.DAILY)
    }

    fun priceFor(unit: RentalUnit): Int {
        if (sharingType == SharingType.FREE.name) return 0
        return when (unit) {
            RentalUnit.HOURLY -> priceHourly
            RentalUnit.DAILY -> priceDaily
            RentalUnit.WEEKLY -> priceWeekly
            RentalUnit.MONTHLY -> priceMonthly
        }
    }

    fun primaryPriceLabel(): String {
        if (sharingType == SharingType.FREE.name) return "Free"
        return when {
            supportsDaily && priceDaily > 0 -> "${formatInr(priceDaily)} / day"
            supportsHourly && priceHourly > 0 -> "${formatInr(priceHourly)} / hr"
            supportsWeekly && priceWeekly > 0 -> "${formatInr(priceWeekly)} / wk"
            supportsMonthly && priceMonthly > 0 -> "${formatInr(priceMonthly)} / mo"
            else -> "Free"
        }
    }

    fun extraGalleryItems(): List<String> =
        extraImageUrisPipe.split('|').map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(
    tableName = "favorites",
    primaryKeys = ["userId", "listingId"],
    indices = [Index("listingId")]
)
data class FavoriteEntity(
    val userId: Long,
    val listingId: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "recently_viewed",
    primaryKeys = ["userId", "listingId"],
    indices = [Index("viewedAt")]
)
data class RecentlyViewedEntity(
    val userId: Long,
    val listingId: Long,
    val viewedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bookings",
    foreignKeys = [
        ForeignKey(entity = ListingEntity::class, parentColumns = ["id"], childColumns = ["listingId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["ownerId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["borrowerId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("listingId"), Index("ownerId"), Index("borrowerId"), Index("status"), Index(value = ["bookingCode"], unique = true)]
)
data class BookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingCode: String,
    val listingId: Long,
    val ownerId: Long,
    val borrowerId: Long,
    val rentalUnit: String = RentalUnit.DAILY.name,
    val quantity: Int = 1,
    val startMillis: Long,
    val endMillis: Long,
    val agreedRentalPrice: Int,
    val securityDeposit: Int,
    val deliveryCharge: Int,
    val totalAgreedAmount: Int,
    val isFreeSharing: Boolean = false,
    val deliveryMode: String = DeliveryMode.SELF_PICKUP.name,
    val pickupLocation: String,
    val returnLocation: String,
    val borrowerLat: Double = 18.5362,
    val borrowerLng: Double = 73.8940,
    val specialConditions: String = "",
    val status: String = BookingStatus.REQUEST_SUBMITTED.name,
    val paymentStatus: String = PaymentStatus.AWAITING_PAYMENT.name,
    val paymentNote: String = "Direct arrangement between owner and borrower (no online payment collected).",
    val depositStatus: String = "NONE", // NONE | HELD_DIRECTLY | RETURNED | DISPUTED
    val refundAmount: Int = 0,
    val ownerConfirmedTerms: Boolean = false,
    val borrowerConfirmedTerms: Boolean = true,
    val ownerConfirmedPayment: Boolean = false,
    val borrowerMarkedPaid: Boolean = false,
    val razorpayOrderId: String? = null, // Reserved schema column for future Razorpay integration
    val cancellationReason: String = "",
    val agreementVersion: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "rental_offers",
    foreignKeys = [
        ForeignKey(entity = BookingEntity::class, parentColumns = ["id"], childColumns = ["bookingId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("bookingId"), Index("proposerId")]
)
data class RentalOfferEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: Long,
    val proposerId: Long,
    val proposerName: String,
    val proposerSide: String, // BORROWER | OWNER
    val proposedUnit: String,
    val proposedQuantity: Int,
    val proposedPrice: Int,
    val proposedDeliveryCharge: Int,
    val proposedDeposit: Int,
    val startMillis: Long,
    val endMillis: Long,
    val deliveryMode: String,
    val pickupLocation: String,
    val returnLocation: String,
    val note: String = "",
    val status: String = OfferStatus.PENDING.name,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "handover_records",
    foreignKeys = [
        ForeignKey(entity = BookingEntity::class, parentColumns = ["id"], childColumns = ["bookingId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["bookingId", "phase"], unique = true)]
)
data class HandoverRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: Long,
    val phase: String, // PICKUP | RETURN
    val powerAndFunctionOk: Boolean = false,
    val exteriorCleanOk: Boolean = false,
    val accessoriesCompleteOk: Boolean = false,
    val serialOrIdentityVerified: Boolean = false,
    val conditionNotes: String = "",
    val photoEvidencePipe: String = "", // URIs or descriptive evidence tags
    val ownerConfirmed: Boolean = false,
    val borrowerConfirmed: Boolean = false,
    val ownerConfirmedAt: Long? = null,
    val borrowerConfirmedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun photos(): List<String> =
        photoEvidencePipe.split('|').map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(
    tableName = "messages",
    indices = [Index("threadKey"), Index("senderId"), Index("receiverId"), Index("bookingId")]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val threadKey: String, // e.g. "listing_1_u2_u3" or "booking_5"
    val listingId: Long? = null,
    val bookingId: Long? = null,
    val senderId: Long,
    val receiverId: Long,
    val body: String,
    val messageType: String = "TEXT", // TEXT | OFFER_UPDATE | SYSTEM | LISTING_REF
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notifications",
    indices = [Index("userId"), Index("isRead")]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val type: String, // RENTAL_REQUEST | MESSAGE | COUNTEROFFER | OFFER_ACCEPTED | BOOKING_CONFIRMED | PICKUP_REMINDER | RETURN_REMINDER | CANCELLATION | SUPPORT_RESPONSE | SYSTEM
    val title: String,
    val body: String,
    val targetRoute: String = "BOOKINGS",
    val targetId: Long? = null,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reviews",
    foreignKeys = [
        ForeignKey(entity = BookingEntity::class, parentColumns = ["id"], childColumns = ["bookingId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["bookingId", "reviewerId"], unique = true), Index("listingId"), Index("revieweeId")]
)
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: Long,
    val listingId: Long,
    val reviewerId: Long,
    val revieweeId: Long,
    val reviewerName: String,
    val rating: Int, // 1..5
    val comment: String,
    val isReported: Boolean = false,
    val reportReason: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "disputes",
    foreignKeys = [
        ForeignKey(entity = BookingEntity::class, parentColumns = ["id"], childColumns = ["bookingId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("bookingId"), Index("reporterId"), Index("status")]
)
data class DisputeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: Long,
    val reporterId: Long,
    val reportedUserId: Long,
    val category: String,
    val description: String,
    val evidencePipe: String = "",
    val status: String = DisputeStatus.OPEN.name,
    val resolutionDecision: String = "",
    val resolvedByAdminId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
) {
    fun evidenceItems(): List<String> =
        evidencePipe.split('|').map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(
    tableName = "support_tickets",
    indices = [Index("userId"), Index("status"), Index(value = ["ticketCode"], unique = true)]
)
data class SupportTicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticketCode: String,
    val userId: Long,
    val subject: String,
    val category: String,
    val description: String,
    val relatedBookingId: Long? = null,
    val attachmentLabel: String = "",
    val priority: String = TicketPriority.MEDIUM.name,
    val status: String = TicketStatus.OPEN.name,
    val assignedAdminId: Long? = null,
    val internalNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "support_messages",
    foreignKeys = [
        ForeignKey(entity = SupportTicketEntity::class, parentColumns = ["id"], childColumns = ["ticketId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("ticketId")]
)
data class SupportMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticketId: Long,
    val senderId: Long,
    val senderName: String,
    val isStaff: Boolean = false,
    val isInternal: Boolean = false,
    val body: String,
    val attachmentLabel: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "faq_articles",
    indices = [Index("category")]
)
data class FaqArticleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val question: String,
    val answer: String,
    val sortOrder: Int = 0,
    val isPublished: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reports",
    indices = [Index("targetType"), Index("targetId"), Index("status")]
)
data class ReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetType: String, // LISTING | USER | REVIEW
    val targetId: Long,
    val reporterId: Long,
    val reason: String,
    val status: String = "OPEN", // OPEN | REVIEWED | ACTIONED | DISMISSED
    val adminNote: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "platform_settings")
data class PlatformSettingEntity(
    @PrimaryKey val settingKey: String,
    val settingValue: String,
    val label: String,
    val description: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val updatedBy: String = "system"
)

@Entity(
    tableName = "admin_audit_logs",
    indices = [Index("adminId"), Index("createdAt")]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val adminId: Long,
    val adminEmail: String,
    val action: String,
    val affectedResource: String,
    val resourceId: String,
    val previousValue: String = "",
    val updatedValue: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

// ── Formatting & Geospatial Helpers ─────────────────────────────────────────────────────────────

private val inrFormat: NumberFormat by lazy {
    NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
}

fun formatInr(amount: Int): String = "₹${NumberFormat.getNumberInstance(Locale("en", "IN")).format(amount)}"

fun formatInrLong(amount: Long): String = "₹${NumberFormat.getNumberInstance(Locale("en", "IN")).format(amount)}"

fun formatDateShort(millis: Long): String =
    SimpleDateFormat("dd MMM", Locale.ENGLISH).format(Date(millis))

fun formatDateFull(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(millis))

fun formatDateTime(millis: Long): String =
    SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(Date(millis))

fun formatRelativeTime(millis: Long): String {
    val diff = System.currentTimeMillis() - millis
    val mins = diff / 60_000L
    val hrs = mins / 60L
    val days = hrs / 24L
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        hrs < 24 -> "${hrs}h ago"
        days < 7 -> "${days}d ago"
        else -> formatDateShort(millis)
    }
}

fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return (r * c * 10.0).roundToInt() / 10.0
}

fun estimateTravelMinutes(km: Double): Int = ((km / 22.0) * 60.0).roundToInt().coerceAtLeast(5)
