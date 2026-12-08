package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AuditLogEntity
import com.example.data.model.BookingEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.DisputeEntity
import com.example.data.model.FaqArticleEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.HandoverRecordEntity
import com.example.data.model.ListingEntity
import com.example.data.model.MessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.PlatformSettingEntity
import com.example.data.model.RecentlyViewedEntity
import com.example.data.model.RentalOfferEntity
import com.example.data.model.ReportEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SupportMessageEntity
import com.example.data.model.SupportTicketEntity
import com.example.data.model.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShareSpaceDao {

    // ── Users & Roles ──────────────────────────────────────────────────────────
    @Query("SELECT * FROM profiles ORDER BY memberSince DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT * FROM profiles WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT COUNT(*) FROM profiles WHERE role = 'SUPER_ADMIN' AND passwordHash != 'LOCKED_NO_LOGIN'")
    suspend fun countClaimedSuperAdmins(): Int

    @Query("SELECT COUNT(*) FROM profiles WHERE role = 'SUPER_ADMIN' AND passwordHash != 'LOCKED_NO_LOGIN'")
    fun observeClaimedSuperAdminCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    // ── Categories ─────────────────────────────────────────────────────────────
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: Long): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    // ── Listings ───────────────────────────────────────────────────────────────
    @Query("SELECT * FROM listings WHERE status != 'DELETED' ORDER BY createdAt DESC")
    fun observeAllListings(): Flow<List<ListingEntity>>

    @Query("SELECT * FROM listings WHERE id = :id LIMIT 1")
    suspend fun getListingById(id: Long): ListingEntity?

    @Query("SELECT * FROM listings WHERE categoryId = :categoryId AND status = 'ACTIVE'")
    suspend fun getActiveListingsByCategory(categoryId: Long): List<ListingEntity>

    @Query("UPDATE listings SET viewCount = viewCount + 1 WHERE id = :listingId")
    suspend fun incrementListingViews(listingId: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertListing(listing: ListingEntity): Long

    @Update
    suspend fun updateListing(listing: ListingEntity)

    // ── Favorites & Recently Viewed ────────────────────────────────────────────
    @Query("SELECT listingId FROM favorites WHERE userId = :userId")
    fun observeFavoriteIds(userId: Long): Flow<List<Long>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE userId = :userId AND listingId = :listingId)")
    suspend fun isFavorite(userId: Long, listingId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE userId = :userId AND listingId = :listingId")
    suspend fun removeFavorite(userId: Long, listingId: Long)

    @Query("SELECT listingId FROM recently_viewed WHERE userId = :userId ORDER BY viewedAt DESC LIMIT 12")
    fun observeRecentlyViewedIds(userId: Long): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentlyViewed(entry: RecentlyViewedEntity)

    // ── Bookings & Overlap Conflict Detection ──────────────────────────────────
    @Query("SELECT * FROM bookings ORDER BY updatedAt DESC")
    fun observeAllBookings(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE id = :id LIMIT 1")
    suspend fun getBookingById(id: Long): BookingEntity?

    /**
     * Prevents overlapping confirmed/active rentals on the same listing.
     * Excludes [excludeBookingId] when updating or confirming an existing booking.
     */
    @Query(
        """
        SELECT COUNT(*) FROM bookings
        WHERE listingId = :listingId
          AND id != :excludeBookingId
          AND status IN ('CONFIRMED', 'READY_FOR_PICKUP', 'PICKED_UP', 'ACTIVE_RENTAL', 'RETURN_PENDING')
          AND startMillis < :endMillis
          AND endMillis > :startMillis
        """
    )
    suspend fun countOverlappingBookings(
        listingId: Long,
        startMillis: Long,
        endMillis: Long,
        excludeBookingId: Long = -1L
    ): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBooking(booking: BookingEntity): Long

    @Update
    suspend fun updateBooking(booking: BookingEntity)

    // ── Rental Offers (Negotiation History) ────────────────────────────────────
    @Query("SELECT * FROM rental_offers ORDER BY createdAt DESC")
    fun observeAllOffers(): Flow<List<RentalOfferEntity>>

    @Query("SELECT * FROM rental_offers WHERE bookingId = :bookingId ORDER BY createdAt ASC")
    suspend fun getOffersForBooking(bookingId: Long): List<RentalOfferEntity>

    @Query("SELECT * FROM rental_offers WHERE id = :offerId LIMIT 1")
    suspend fun getOfferById(offerId: Long): RentalOfferEntity?

    @Query("UPDATE rental_offers SET status = :newStatus WHERE bookingId = :bookingId AND status = 'PENDING'")
    suspend fun markPendingOffersStatus(bookingId: Long, newStatus: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOffer(offer: RentalOfferEntity): Long

    @Update
    suspend fun updateOffer(offer: RentalOfferEntity)

    // ── Handover & Return Condition Records ────────────────────────────────────
    @Query("SELECT * FROM handover_records ORDER BY updatedAt DESC")
    fun observeAllHandovers(): Flow<List<HandoverRecordEntity>>

    @Query("SELECT * FROM handover_records WHERE bookingId = :bookingId AND phase = :phase LIMIT 1")
    suspend fun getHandover(bookingId: Long, phase: String): HandoverRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHandover(record: HandoverRecordEntity): Long

    // ── Chat Messages ──────────────────────────────────────────────────────────
    @Query("SELECT * FROM messages ORDER BY createdAt ASC")
    fun observeAllMessages(): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMessage(message: MessageEntity): Long

    @Query("UPDATE messages SET isRead = 1 WHERE threadKey = :threadKey AND receiverId = :userId")
    suspend fun markThreadRead(threadKey: String, userId: Long)

    // ── Notifications ──────────────────────────────────────────────────────────
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC LIMIT 100")
    fun observeNotificationsForUser(userId: Long): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id AND userId = :userId")
    suspend fun markNotificationRead(id: Long, userId: Long)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllNotificationsRead(userId: Long)

    // ── Reviews ────────────────────────────────────────────────────────────────
    @Query("SELECT * FROM reviews ORDER BY createdAt DESC")
    fun observeAllReviews(): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews WHERE revieweeId = :userId")
    suspend fun getReviewsForUser(userId: Long): List<ReviewEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM reviews WHERE bookingId = :bookingId AND reviewerId = :reviewerId)")
    suspend fun hasReviewedBooking(bookingId: Long, reviewerId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReview(review: ReviewEntity): Long

    @Update
    suspend fun updateReview(review: ReviewEntity)

    @Query("SELECT * FROM reviews WHERE id = :id LIMIT 1")
    suspend fun getReviewById(id: Long): ReviewEntity?

    // ── Disputes ───────────────────────────────────────────────────────────────
    @Query("SELECT * FROM disputes ORDER BY createdAt DESC")
    fun observeAllDisputes(): Flow<List<DisputeEntity>>

    @Query("SELECT * FROM disputes WHERE id = :id LIMIT 1")
    suspend fun getDisputeById(id: Long): DisputeEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDispute(dispute: DisputeEntity): Long

    @Update
    suspend fun updateDispute(dispute: DisputeEntity)

    // ── Support Tickets & Messages ─────────────────────────────────────────────
    @Query("SELECT * FROM support_tickets ORDER BY updatedAt DESC")
    fun observeAllTickets(): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets WHERE id = :id LIMIT 1")
    suspend fun getTicketById(id: Long): SupportTicketEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTicket(ticket: SupportTicketEntity): Long

    @Update
    suspend fun updateTicket(ticket: SupportTicketEntity)

    @Query("SELECT * FROM support_messages ORDER BY createdAt ASC")
    fun observeAllSupportMessages(): Flow<List<SupportMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSupportMessage(message: SupportMessageEntity): Long

    // ── FAQ Articles ───────────────────────────────────────────────────────────
    @Query("SELECT * FROM faq_articles ORDER BY sortOrder ASC, id ASC")
    fun observeAllFaqs(): Flow<List<FaqArticleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFaq(faq: FaqArticleEntity): Long

    @Update
    suspend fun updateFaq(faq: FaqArticleEntity)

    @Query("DELETE FROM faq_articles WHERE id = :id")
    suspend fun deleteFaq(id: Long)

    // ── Reports ────────────────────────────────────────────────────────────────
    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    fun observeAllReports(): Flow<List<ReportEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReport(report: ReportEntity): Long

    @Query("UPDATE reports SET status = :status, adminNote = :note WHERE id = :id")
    suspend fun updateReportStatus(id: Long, status: String, note: String)

    // ── Platform Settings ──────────────────────────────────────────────────────
    @Query("SELECT * FROM platform_settings ORDER BY settingKey ASC")
    fun observeSettings(): Flow<List<PlatformSettingEntity>>

    @Query("SELECT settingValue FROM platform_settings WHERE settingKey = :key LIMIT 1")
    suspend fun getSettingValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetting(setting: PlatformSettingEntity)

    // ── Immutable Admin Audit Logs (Insert + Read only) ────────────────────────
    @Query("SELECT * FROM admin_audit_logs ORDER BY createdAt DESC LIMIT 250")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditLog(log: AuditLogEntity): Long
}
