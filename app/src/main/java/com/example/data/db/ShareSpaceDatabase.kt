package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AuditLogEntity
import com.example.data.model.BookingEntity
import com.example.data.model.BookingStatus
import com.example.data.model.CategoryEntity
import com.example.data.model.DeliveryMode
import com.example.data.model.DisputeCategory
import com.example.data.model.DisputeEntity
import com.example.data.model.DisputeStatus
import com.example.data.model.FaqArticleEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.HandoverRecordEntity
import com.example.data.model.ItemCondition
import com.example.data.model.ListingEntity
import com.example.data.model.ListingStatus
import com.example.data.model.MessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.OfferStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.PlatformSettingEntity
import com.example.data.model.RecentlyViewedEntity
import com.example.data.model.RentalOfferEntity
import com.example.data.model.RentalUnit
import com.example.data.model.ReportEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SharingType
import com.example.data.model.SupportMessageEntity
import com.example.data.model.SupportTicketEntity
import com.example.data.model.TicketPriority
import com.example.data.model.TicketStatus
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.data.security.PasswordHasher

@Database(
    entities = [
        UserEntity::class,
        CategoryEntity::class,
        ListingEntity::class,
        FavoriteEntity::class,
        RecentlyViewedEntity::class,
        BookingEntity::class,
        RentalOfferEntity::class,
        HandoverRecordEntity::class,
        MessageEntity::class,
        NotificationEntity::class,
        ReviewEntity::class,
        DisputeEntity::class,
        SupportTicketEntity::class,
        SupportMessageEntity::class,
        FaqArticleEntity::class,
        ReportEntity::class,
        PlatformSettingEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ShareSpaceDatabase : RoomDatabase() {
    abstract fun dao(): ShareSpaceDao

    companion object {
        @Volatile
        private var INSTANCE: ShareSpaceDatabase? = null

        fun getInstance(context: Context): ShareSpaceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShareSpaceDatabase::class.java,
                    "sharespace_v1.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

/**
 * Seeds realistic hyperlocal Pune INR community data once on initial database creation.
 * NOTE: Zero hardcoded passwords exist anywhere — seeded community profiles use LOCKED_ACCOUNT_HASH,
 * and the platform owner initializes Super Admin via the one-time first-run claim screen.
 */
object ShareSpaceSeeder {
    private const val DAY = 86_400_000L
    private const val HOUR = 3_600_000L

    suspend fun seedIfEmpty(dao: ShareSpaceDao) {
        if (dao.countUsers() > 0) return

        val now = System.currentTimeMillis()

        // ── 1. Seed Community Members (all locked — users register or claim Super Admin with own password)
        val uAarav = dao.insertUser(
            UserEntity(
                name = "Aarav Kulkarni",
                email = "aarav.k@sharespace.local",
                passwordHash = PasswordHasher.LOCKED_ACCOUNT_HASH,
                phone = "+91 98450 21409",
                city = "Pune",
                approxLocation = "Koregaon Park Lane 6",
                bio = "Commercial photographer sharing cameras, audio gear, and weekend camping equipment.",
                role = UserRole.USER.name,
                emailVerified = true,
                phoneVerified = true,
                rating = 4.9,
                reviewCount = 2,
                completedRentals = 14,
                avatarInitials = "AK",
                memberSince = now - 190 * DAY
            )
        )
        val uMeera = dao.insertUser(
            UserEntity(
                name = "Meera Nair",
                email = "meera.n@sharespace.local",
                passwordHash = PasswordHasher.LOCKED_ACCOUNT_HASH,
                phone = "+91 98801 44312",
                city = "Pune",
                approxLocation = "Kothrud · Karve Rd",
                bio = "Product designer & hobby woodworker. Happy to lend tools, books, and studio laptops.",
                role = UserRole.USER.name,
                emailVerified = true,
                phoneVerified = true,
                rating = 4.8,
                reviewCount = 1,
                completedRentals = 11,
                avatarInitials = "MN",
                memberSince = now - 150 * DAY
            )
        )
        val uRohan = dao.insertUser(
            UserEntity(
                name = "Rohan Deshmukh",
                email = "rohan.d@sharespace.local",
                passwordHash = PasswordHasher.LOCKED_ACCOUNT_HASH,
                phone = "+91 99002 77831",
                city = "Pune",
                approxLocation = "Baner Road",
                bio = "Acoustic guitarist, endurance cyclist, and neighbor who believes in free book sharing.",
                role = UserRole.USER.name,
                emailVerified = true,
                phoneVerified = false,
                rating = 4.7,
                reviewCount = 1,
                completedRentals = 8,
                avatarInitials = "RD",
                memberSince = now - 110 * DAY
            )
        )
        val uPriya = dao.insertUser(
            UserEntity(
                name = "Priya Subramanian",
                email = "priya.s@sharespace.local",
                passwordHash = PasswordHasher.LOCKED_ACCOUNT_HASH,
                phone = "+91 97411 63205",
                city = "Pune",
                approxLocation = "Viman Nagar",
                bio = "Event host and home espresso enthusiast sharing appliances and folding furniture.",
                role = UserRole.USER.name,
                emailVerified = true,
                phoneVerified = true,
                rating = 4.9,
                reviewCount = 1,
                completedRentals = 9,
                avatarInitials = "PS",
                memberSince = now - 85 * DAY
            )
        )
        val uVikram = dao.insertUser(
            UserEntity(
                name = "Vikram Rao",
                email = "vikram.r@sharespace.local",
                passwordHash = PasswordHasher.LOCKED_ACCOUNT_HASH,
                phone = "+91 96114 08219",
                city = "Pune",
                approxLocation = "Hinjewadi Phase 1",
                bio = "Architecture student borrowing gear for site shoots and lending drafting hardware.",
                role = UserRole.USER.name,
                emailVerified = false,
                phoneVerified = false,
                rating = 4.6,
                reviewCount = 0,
                completedRentals = 3,
                avatarInitials = "VR",
                memberSince = now - 24 * DAY
            )
        )

        // ── 2. Seed All 12 Categories ─────────────────────────────────────────────────────────────
        val cElectronics = dao.insertCategory(CategoryEntity(slug = "electronics", name = "Electronics", subcategoriesCsv = "Laptops,Audio & Headphones,Tablets,Monitors,Projectors", description = "Workstations, studio audio, displays, and everyday tech.", sortOrder = 1))
        val cCameras = dao.insertCategory(CategoryEntity(slug = "cameras", name = "Cameras & Photography", subcategoriesCsv = "DSLR & Mirrorless,Lenses,Gimbals & Tripods,Lighting Kits,Action Cams", description = "Full-frame cameras, cinema glass, and portable lighting.", sortOrder = 2))
        val cTools = dao.insertCategory(CategoryEntity(slug = "tools", name = "Tools & Equipment", subcategoriesCsv = "Power Drills,Measuring & Laser,Woodworking,Ladders,Garden Tools", description = "Precision drills, home repair kits, and workshop gear.", sortOrder = 3))
        val cBooks = dao.insertCategory(CategoryEntity(slug = "books", name = "Books & Education", subcategoriesCsv = "Design & Architecture,Engineering,Exam Prep,Fiction,Board Kits", description = "Reference libraries, textbooks, and study resources.", sortOrder = 4))
        val cSports = dao.insertCategory(CategoryEntity(slug = "sports", name = "Sports & Fitness", subcategoriesCsv = "Racquet Sports,Kettlebells,Yoga & Recovery,Cricket & Football,Outdoor Games", description = "Match-ready racquets, training gear, and fitness hardware.", sortOrder = 5))
        val cMusic = dao.insertCategory(CategoryEntity(slug = "music", name = "Musical Instruments", subcategoriesCsv = "Guitars,Keyboards & MIDI,Studio Mics,Percussion,Amplifiers", description = "Acoustic instruments, synthesizers, and recording gear.", sortOrder = 6))
        val cAppliances = dao.insertCategory(CategoryEntity(slug = "appliances", name = "Home Appliances", subcategoriesCsv = "Coffee & Espresso,Vacuum & Steam,Air Purifiers,Kitchen Mixers,Garment Care", description = "Occasional-use specialty appliances for your home.", sortOrder = 7))
        val cFurniture = dao.insertCategory(CategoryEntity(slug = "furniture", name = "Furniture", subcategoriesCsv = "Folding Tables,Guest Chairs,Standing Desks,Studio Stools,Shelving", description = "Short-term hosting tables, seating, and modular setups.", sortOrder = 8))
        val cTravel = dao.insertCategory(CategoryEntity(slug = "travel", name = "Travel & Camping", subcategoriesCsv = "Tents & Shelters,Backpacks,Sleeping Pads,Luggage,Trekking Poles", description = "Weekend trek shelters, packs, and road-trip essentials.", sortOrder = 9))
        val cEvents = dao.insertCategory(CategoryEntity(slug = "events", name = "Event Equipment", subcategoriesCsv = "PA Speakers,Projector Screens,String Lighting,Canopies,Mic Stands", description = "Compact presentation, workshop, and gathering setups.", sortOrder = 10))
        val cMobility = dao.insertCategory(CategoryEntity(slug = "mobility", name = "Vehicles & Mobility", subcategoriesCsv = "Road Bicycles,E-Scooters,Roof Racks,Child Bike Seats,Helmets", description = "Human-powered cycles, racks, and urban commute gear.", sortOrder = 11))
        val cOther = dao.insertCategory(CategoryEntity(slug = "other", name = "Other", subcategoriesCsv = "Craft Supplies,Sewing Machines,Pet Carriers,Costumes,Specialty Kits", description = "Useful household items that belong in circulation.", sortOrder = 12))

        // ── 3. Seed 12 Curated Hyperlocal Listings (6 generated studio photos + 6 bespoke Canvas artwork)
        val lDslr = dao.insertListing(
            ListingEntity(
                ownerId = uAarav,
                categoryId = cCameras,
                subcategory = "DSLR & Mirrorless",
                itemName = "Full-Frame DSLR + 24–70mm f/2.8 Kit",
                description = "Well-maintained 45MP full-frame DSLR body paired with a versatile 24–70mm f/2.8 zoom lens, UV filter, two charged batteries, fast charger, and weather-resistant sling bag. Ideal for portraits, architecture, and weekend shoots.",
                brand = "Nikon D850 Series",
                condition = ItemCondition.EXCELLENT.name,
                city = "Pune",
                approxLocation = "Koregaon Park · Lane 6",
                exactPickupAddress = "Flat 302, Cedar Court, Lane 6, Koregaon Park, Pune 411001",
                exactReturnAddress = "Flat 302, Cedar Court, Lane 6, Koregaon Park, Pune 411001",
                latitude = 18.5362,
                longitude = 73.8940,
                sharingType = SharingType.PAID.name,
                supportsHourly = false,
                supportsDaily = true,
                supportsWeekly = true,
                supportsMonthly = false,
                priceDaily = 1450,
                priceWeekly = 7800,
                securityDeposit = 5000,
                deliveryAvailable = true,
                deliveryCharge = 220,
                usageRules = "Avoid exposure to rain or beach sand. Keep lens cap on when stowed. Format only your own SD card.",
                additionalInstructions = "Bring a government photo ID for handover inspection. Shutter count verified on pickup.",
                imageKey = "photo_dslr",
                extraImageUrisPipe = "photo_dslr|vector_projector",
                status = ListingStatus.ACTIVE.name,
                isAvailableNow = true,
                isFeatured = true,
                isTrending = true,
                viewCount = 184,
                createdAt = now - 28 * DAY
            )
        )

        val lLaptop = dao.insertListing(
            ListingEntity(
                ownerId = uMeera,
                categoryId = cElectronics,
                subcategory = "Laptops",
                itemName = "14-inch Anodized Slate Pro Laptop (32GB)",
                description = "Clean guest-partitioned workstation laptop with calibrated high-DPI display, 32GB unified memory, 1TB SSD, and USB-C GaN charger. Great for client presentations, editing sprints, or temporary travel coverage.",
                brand = "StudioBook M-Series",
                condition = ItemCondition.LIKE_NEW.name,
                city = "Pune",
                approxLocation = "Kothrud · Mayur Colony",
                exactPickupAddress = "No. 18, 2nd Floor, Mayur Colony, Kothrud, Pune 411038",
                exactReturnAddress = "No. 18, 2nd Floor, Mayur Colony, Kothrud, Pune 411038",
                latitude = 18.5074,
                longitude = 73.8077,
                sharingType = SharingType.PAID.name,
                supportsHourly = false,
                supportsDaily = true,
                supportsWeekly = true,
                supportsMonthly = true,
                priceDaily = 950,
                priceWeekly = 5200,
                priceMonthly = 16500,
                securityDeposit = 6000,
                deliveryAvailable = true,
                deliveryCharge = 180,
                usageRules = "Use the dedicated Guest profile. Do not reset firmware or peel protective sleeve decals.",
                additionalInstructions = "Includes padded wool sleeve and braided 96W USB-C cable.",
                imageKey = "photo_laptop",
                status = ListingStatus.ACTIVE.name,
                isAvailableNow = true,
                isFeatured = true,
                isTrending = true,
                viewCount = 149,
                createdAt = now - 21 * DAY
            )
        )

        val lDrill = dao.insertListing(
            ListingEntity(
                ownerId = uMeera,
                categoryId = cTools,
                subcategory = "Power Drills",
                itemName = "Brushless 18V Cordless Drill + Steel Bit Set",
                description = "Compact high-torque brushless impact drill with 4.0Ah lithium battery, fast dock, and a 16-piece brushed steel wood, masonry, and HSS bit case. Perfect for hanging frames, shelves, or weekend furniture assembly.",
                brand = "Bosch-Spec Pro 18V",
                condition = ItemCondition.EXCELLENT.name,
                city = "Pune",
                approxLocation = "Kothrud · Mayur Colony",
                exactPickupAddress = "No. 18, 2nd Floor, Mayur Colony, Kothrud, Pune 411038",
                exactReturnAddress = "No. 18, 2nd Floor, Mayur Colony, Kothrud, Pune 411038",
                latitude = 18.5105,
                longitude = 73.8124,
                sharingType = SharingType.PAID.name,
                supportsHourly = true,
                supportsDaily = true,
                supportsWeekly = true,
                supportsMonthly = false,
                priceHourly = 120,
                priceDaily = 380,
                priceWeekly = 1650,
                securityDeposit = 1000,
                deliveryAvailable = false,
                deliveryCharge = 0,
                usageRules = "Wear safety goggles when drilling masonry. Return all 16 bits wiped clean inside the steel case.",
                additionalInstructions = "Battery handed over at 100% charge. Safety glasses included on request.",
                imageKey = "photo_drill",
                status = ListingStatus.ACTIVE.name,
                isAvailableNow = true,
                isFeatured = true,
                isTrending = true,
                viewCount = 212,
                createdAt = now - 33 * DAY
            )
        )

        val lHeadphones = dao.insertListing(
            ListingEntity(
                ownerId = uAarav,
                categoryId = cElectronics,
                subcategory = "Audio & Headphones",
                itemName = "Reference Wireless ANC Studio Headphones",
                description = "Over-ear anodized aluminum and lambskin headphones with adaptive noise cancellation, 38-hour battery, and low-latency 3.5mm braided cable. Ideal for long flights, podcast mastering, or focused workweeks.",
                brand = "Nordic Acoustics H9",
                condition = ItemCondition.LIKE_NEW.name,
                city = "Pune",
                approxLocation = "Koregaon Park · Lane 6",
                exactPickupAddress = "Flat 302, Cedar Court, Lane 6, Koregaon Park, Pune 411001",
                exactReturnAddress = "Flat 302, Cedar Court, Lane 6, Koregaon Park, Pune 411001",
                latitude = 18.5384,
                longitude = 73.8915,
                sharingType = SharingType.PAID.name,
                supportsHourly = true,
                supportsDaily = true,
                supportsWeekly = true,
                supportsMonthly = false,
                priceHourly = 90,
                priceDaily = 320,
                priceWeekly = 1400,
                securityDeposit = 1500,
                deliveryAvailable = true,
                deliveryCharge = 120,
                usageRules = "Do not use during intense workouts. Ear pads are sanitized before and after every rental.",
                additionalInstructions = "Supplied in hardshell travel pouch with airline adapter and USB-C cord.",
                imageKey = "photo_headphones",
                status = ListingStatus.ACTIVE.name,
                isAvailableNow = true,
                isFeatured = true,
                isTrending = false,
                viewCount = 96,
                createdAt = now - 16 * DAY
            )
        )

        val lGuitar = dao.insertListing(
            ListingEntity(
                ownerId = uRohan,
                categoryId = cMusic,
                subcategory = "Guitars",
                itemName = "Solid Spruce & Walnut Acoustic Guitar",
                description = "Warm-voiced orchestra-model acoustic guitar with satin solid Sitka spruce top, dark walnut back and sides, fresh phosphor bronze strings, clip-on tuner, capo, and padded gig bag.",
                brand = "Kala Craft OM-22",
                condition = ItemCondition.EXCELLENT.name,
                city = "Pune",
                approxLocation = "Baner · High Street",
                exactPickupAddress = "Apt B-404, Pineview Residency, High Street Lane, Baner, Pune 411045",
                exactReturnAddress = "Apt B-404, Pineview Residency, High Street Lane, Baner, Pune 411045",
                latitude = 18.5590,
                longitude = 73.7868,
                sharingType = SharingType.PAID.name,
                supportsHourly = false,
                supportsDaily = true,
                supportsWeekly = true,
                supportsMonthly = true,
                priceDaily = 280,
                priceWeekly = 1200,
                priceMonthly = 3400,
                securityDeposit = 2000,
                deliveryAvailable = false,
                deliveryCharge = 0,
                usageRules = "Store inside gig bag away from direct sunlight or car trunks. Replacement string set ₹450 if snapped.",
                additionalInstructions = "Includes foldable walnut stand for indoor sessions.",
                imageKey = "photo_guitar",
                status = ListingStatus.ACTIVE.name,
                isAvailableNow = true,
                isFeatured = true,
                isTrending = true,
                viewCount = 131,
                createdAt = now - 19 * DAY
            )
        )

        val lTent = dao.insertListing(
            ListingEntity(
                ownerId = uAarav,
                categoryId = cTravel,
                subcategory = "Tents & Shelters",
                itemName = "2-Person All-Weather Dome Tent + Pad",
                description = "Ultralight architectural 2-person dome tent in waterproof slate ripstop with aluminum poles, storm guy-lines, rainfly, and rolled insulated sleeping pad. Tested in Lonavala, Pawna Lake, and Rajmachi.",
                brand = "Alpine Shelter Q2",
                condition = ItemCondition.GOOD.name,
                city = "Pune",
                approxLocation = "Kalyani Nagar · Central Ave",
                exactPickupAddress = "Flat 302, Cedar Court, Lane 6, Koregaon Park, Pune 411001",
                exactReturnAddress = "Flat 302, Cedar Court, Lane 6, Koregaon Park, Pune 411001",
                latitude = 18.5463,
                longitude = 73.9033,
                sharingType = SharingType.PAID.name,
                supportsHourly = false,
                supportsDaily = true,
                supportsWeekly = true,
                supportsMonthly = false,
                priceDaily = 420,
                priceWeekly = 1950,
                securityDeposit = 1500,
                deliveryAvailable = true,
                deliveryCharge = 160,
                usageRules = "Brush off dry mud and let fly air-dry before packing. No open flames or stoves inside tent.",
                additionalInstructions = "Total packed weight 2.6 kg. Quick 5-minute pitch card included inside sack.",
                imageKey = "photo_tent",
                status = ListingStatus.ACTIVE.name,
                isAvailableNow = true,
                isFeatured = true,
                isTrending = false,
                viewCount = 118,
                createdAt = now - 14 * DAY
            )
        )

        val lBooks = dao.insertListing(
            ListingEntity(
                ownerId = uRohan,
                categoryId = cBooks,
                subcategory = "Design & Architecture",
                itemName = "Industrial Design & Typography Book Bundle",
                description = "Curated 4-volume hardcover reference bundle: The Design of Everyday Things, Grid Systems in Graphic Design, Dieter Rams: As Little Design as Possible, and Universal Principles of Design. Shared free for students & designers.",
                brand = "Curated Library Set",
                condition = ItemCondition.EXCELLENT.name,
                city = "Pune",
                approxLocation = "Baner · High Street",
                exactPickupAddress = "Apt B-404, Pineview Residency, High Street Lane, Baner, Pune 411045",
                exactReturnAddress = "Apt B-404, Pineview Residency, High Street Lane, Baner, Pune 411045",
                latitude = 18.5612,
                longitude = 73.7842,
                sharingType = SharingType.FREE.name,
                supportsHourly = false,
                supportsDaily = false,
                supportsWeekly = true,
                supportsMonthly = true,
                priceWeekly = 0,
                priceMonthly = 0,
                securityDeposit = 0,
                deliveryAvailable = false,
                deliveryCharge = 0,
                usageRules = "No dog-earing, highlighting, or margin pen notes. Please use the included linen bookmarks.",
                additionalInstructions = "Community free share — return on time so the next student can borrow.",
                imageKey = "vector_books",
                status = ListingStatus.ACTIVE.name,
                isAvailableNow = true,
                isFeatured = false,
                isTrending = true,
                viewCount = 165,
                createdAt = now - 12 * DAY
            )
        )

        val lProjector = dao.insertListing(
            ListingEntity(
                ownerId = uPriya,
                categoryId = cEvents,
                subcategory = "Projector Screens",
                itemName = "1080p Portable Cinema LED Projector",
                description = "Compact 900-ANSI lumen portable projector with autofocus, HDMI + USB-C input, built-in dual speakers, and mini tripod mount. Great for rooftop movie nights, startup demos, or team workshops.",
                brand = "LumenBox M2",
                condition = ItemCondition.EXCELLENT.name,
                city = "Pune",
                approxLocation = "Viman Nagar · Clover Park",
                exactPickupAddress = "House 44, Clover Park, Viman Nagar, Pune 411014",
                exactReturnAddress = "House 44, Clover Park, Viman Nagar, Pune 411014",
                latitude = 18.5679,
                longitude = 73.9143,
                sharingType = SharingType.PAID.name,
                supportsHourly = true,
                supportsDaily = true,
                supportsWeekly = true,
                supportsMonthly = false,
                priceHourly = 240,
                priceDaily = 750,
                priceWeekly = 3600,
                securityDeposit = 2500,
                deliveryAvailable = true,
                deliveryCharge = 200,
                usageRules = "Allow 3 minutes of fan cool-down before unplugging. Keep vents clear of cushions.",
                additionalInstructions = "Includes 2m braided HDMI cable and remote control.",
                imageKey = "vector_projector",
                status = ListingStatus.ACTIVE.name,
                isAvailableNow = true,
                isFeatured = false,
                isTrending = false,
                viewCount = 87,
                createdAt = now - 9 * DAY
            )
        )

        val lBike = dao.insertListing(
            ListingEntity(
                ownerId = uRohan,
                categoryId = cMobility,
                subcategory = "Road Bicycles",
                itemName = "Lightweight Hybrid Commuter Bicycle (M/L)",
                description = "Aluminum-frame 16-speed urban hybrid bicycle with hydraulic disc brakes, puncture-resistant 32c tires, U-lock, and front/rear rechargeable LED lights. Tuned monthly for smooth Cubbon Park & city rides.",
                brand = "Triban Studio RC",
                condition = ItemCondition.GOOD.name,
                city = "Pune",
                approxLocation = "Balewadi · High Street",
                exactPickupAddress = "Apt B-404, Pineview Residency, High Street Lane, Baner, Pune 411045",
                exactReturnAddress = "Apt B-404, Pineview Residency, High Street Lane, Baner, Pune 411045",
                latitude = 18.5712,
                longitude = 73.7764,
                sharingType = SharingType.PAID.name,
                supportsHourly = true,
                supportsDaily = true,
                supportsWeekly = true,
                supportsMonthly = false,
                priceHourly = 110,
                priceDaily = 400,
                priceWeekly = 1900,
                securityDeposit = 2000,
                deliveryAvailable = false,
                deliveryCharge = 0,
                usageRules = "Always lock frame + front wheel to fixed anchor. Recommended rider height 168–183 cm.",
                additionalInstructions = "Sanitized helmet and mini floor pump included.",
                imageKey = "vector_bicycle",
                status = ListingStatus.ACTIVE.name,
                isAvailableNow = true,
                isFeatured = false,
                isTrending = false,
                viewCount = 74,
                createdAt = now - 7 * DAY
            )
        )

        val lEspresso = dao.insertListing(
            ListingEntity(
                ownerId = uPriya,
                categoryId = cAppliances,
                subcategory = "Coffee & Espresso",
                itemName = "Manual Lever Espresso Maker + Hand Grinder",
                description = "Portable stainless-steel manual lever espresso press paired with a ceramic burr hand grinder and tamper. Pull cafe-grade shots for family brunches, small pop-ups, or homestay trips without buying an expensive machine.",
                brand = "Flair Studio Classic",
                condition = ItemCondition.LIKE_NEW.name,
                city = "Pune",
                approxLocation = "Viman Nagar · Clover Park",
                exactPickupAddress = "House 44, Clover Park, Viman Nagar, Pune 411014",
                exactReturnAddress = "House 44, Clover Park, Viman Nagar, Pune 411014",
                latitude = 18.5656,
                longitude = 73.9098,
                sharingType = SharingType.PAID.name,
                supportsHourly = false,
                supportsDaily = true,
                supportsWeekly = true,
                supportsMonthly = false,
                priceDaily = 350,
                priceWeekly = 1550,
                securityDeposit = 1500,
                deliveryAvailable = true,
                deliveryCharge = 150,
                usageRules = "Rinse brew head with warm water only (no dish soap on silicone piston seals).",
                additionalInstructions = "Comes in fitted EVA travel case with dosing cup.",
                imageKey = "vector_espresso",
                status = ListingStatus.ACTIVE.name,
                isAvailableNow = true,
                isFeatured = false,
                isTrending = false,
                viewCount = 62,
                createdAt = now - 6 * DAY
            )
        )

        val lRacquets = dao.insertListing(
            ListingEntity(
                ownerId = uVikram,
                categoryId = cSports,
                subcategory = "Racquet Sports",
                itemName = "Pair of Carbon Badminton Racquets + Bag",
                description = "Two balanced graphite badminton racquets strung at 24 lbs with fresh overgrips and shoulder cover. Free for community members playing local weekend games.",
                brand = "Yonex-Spec Astro Lite",
                condition = ItemCondition.GOOD.name,
                city = "Pune",
                approxLocation = "Hinjewadi · Phase 1",
                exactPickupAddress = "Block C-109, Blue Ridge Flats, Hinjewadi Phase 1, Pune 411057",
                exactReturnAddress = "Block C-109, Blue Ridge Flats, Hinjewadi Phase 1, Pune 411057",
                latitude = 18.5793,
                longitude = 73.7389,
                sharingType = SharingType.FREE.name,
                supportsHourly = true,
                supportsDaily = true,
                supportsWeekly = false,
                supportsMonthly = false,
                priceHourly = 0,
                priceDaily = 0,
                securityDeposit = 0,
                deliveryAvailable = false,
                deliveryCharge = 0,
                usageRules = "Avoid scraping frames against rough concrete courts. Bring your own shuttlecocks.",
                additionalInstructions = "Pickup convenient before 9 AM or after 6:30 PM.",
                imageKey = "vector_sports",
                status = ListingStatus.ACTIVE.name,
                isAvailableNow = true,
                isFeatured = false,
                isTrending = false,
                viewCount = 53,
                createdAt = now - 4 * DAY
            )
        )

        val lTable = dao.insertListing(
            ListingEntity(
                ownerId = uPriya,
                categoryId = cFurniture,
                subcategory = "Folding Tables",
                itemName = "Solid Oak 6-Seat Folding Hosting Table",
                description = "Architectural folding dining / pop-up display table crafted in matte oiled oak with powder-coated charcoal steel legs. Folds flat to 9 cm for easy hatchback transport.",
                brand = "Timberline Atelier",
                condition = ItemCondition.EXCELLENT.name,
                city = "Pune",
                approxLocation = "Shivajinagar · FC Road",
                exactPickupAddress = "House 44, Clover Park, Viman Nagar, Pune 411014",
                exactReturnAddress = "House 44, Clover Park, Viman Nagar, Pune 411014",
                latitude = 18.5236,
                longitude = 73.8414,
                sharingType = SharingType.PAID.name,
                supportsHourly = false,
                supportsDaily = true,
                supportsWeekly = true,
                supportsMonthly = false,
                priceDaily = 480,
                priceWeekly = 2100,
                securityDeposit = 1200,
                deliveryAvailable = true,
                deliveryCharge = 300,
                usageRules = "Use coasters for hot cookware. Wipe spills promptly with a damp cotton cloth.",
                additionalInstructions = "Four matching folding chairs also available on request.",
                imageKey = "vector_furniture",
                status = ListingStatus.ACTIVE.name,
                isAvailableNow = true,
                isFeatured = false,
                isTrending = false,
                viewCount = 41,
                createdAt = now - 2 * DAY
            )
        )

        // One extra free sewing kit in "Other" category (Pending Review for Admin moderation demo!)
        val lOtherSewing = dao.insertListing(
            ListingEntity(
                ownerId = uMeera,
                categoryId = cOther,
                subcategory = "Sewing Machines",
                itemName = "Compact Tabletop Repair Sewing Machine",
                description = "Easy 12-stitch mechanical sewing machine with foot pedal, bobbins, and denim needles for hemming trousers or mending tote bags.",
                brand = "Usha Atelier 12",
                condition = ItemCondition.GOOD.name,
                city = "Pune",
                approxLocation = "Kothrud · Mayur Colony",
                exactPickupAddress = "No. 18, 2nd Floor, Mayur Colony, Kothrud, Pune 411038",
                exactReturnAddress = "No. 18, 2nd Floor, Mayur Colony, Kothrud, Pune 411038",
                latitude = 18.5089,
                longitude = 73.8096,
                sharingType = SharingType.FREE.name,
                supportsHourly = false,
                supportsDaily = true,
                supportsWeekly = true,
                supportsMonthly = false,
                securityDeposit = 0,
                usageRules = "Basic sewing familiarity recommended. Re-thread bobbin case neatly on return.",
                imageKey = "vector_furniture",
                status = ListingStatus.PENDING_REVIEW.name,
                isAvailableNow = true,
                viewCount = 12,
                createdAt = now - 1 * DAY
            )
        )

        // ── 4. Seed Sample Bookings Across Lifecycle States ───────────────────────────────────────
        val bCompleted1 = dao.insertBooking(
            BookingEntity(
                bookingCode = "SS-2026-1041",
                listingId = lDslr,
                ownerId = uAarav,
                borrowerId = uMeera,
                rentalUnit = RentalUnit.DAILY.name,
                quantity = 2,
                startMillis = now - 18 * DAY,
                endMillis = now - 16 * DAY,
                agreedRentalPrice = 2700,
                securityDeposit = 5000,
                deliveryCharge = 0,
                totalAgreedAmount = 2700,
                deliveryMode = DeliveryMode.SELF_PICKUP.name,
                pickupLocation = "Flat 302, Cedar Court, Lane 6, Koregaon Park",
                returnLocation = "Flat 302, Cedar Court, Lane 6, Koregaon Park",
                borrowerLat = 18.5074,
                borrowerLng = 73.8077,
                status = BookingStatus.COMPLETED.name,
                paymentStatus = PaymentStatus.PAID_MANUALLY_CONFIRMED.name,
                paymentNote = "Settled directly via UPI at handover (manually confirmed by both parties).",
                depositStatus = "RETURNED",
                ownerConfirmedTerms = true,
                borrowerConfirmedTerms = true,
                ownerConfirmedPayment = true,
                borrowerMarkedPaid = true,
                createdAt = now - 20 * DAY,
                updatedAt = now - 15 * DAY
            )
        )

        val bCompleted2 = dao.insertBooking(
            BookingEntity(
                bookingCode = "SS-2026-1042",
                listingId = lDrill,
                ownerId = uMeera,
                borrowerId = uRohan,
                rentalUnit = RentalUnit.HOURLY.name,
                quantity = 3,
                startMillis = now - 10 * DAY,
                endMillis = now - 10 * DAY + 3 * HOUR,
                agreedRentalPrice = 360,
                securityDeposit = 1000,
                deliveryCharge = 0,
                totalAgreedAmount = 360,
                deliveryMode = DeliveryMode.SELF_PICKUP.name,
                pickupLocation = "No. 18, Mayur Colony, Kothrud",
                returnLocation = "No. 18, Mayur Colony, Kothrud",
                borrowerLat = 18.5590,
                borrowerLng = 73.7868,
                status = BookingStatus.COMPLETED.name,
                paymentStatus = PaymentStatus.PAID_MANUALLY_CONFIRMED.name,
                depositStatus = "RETURNED",
                ownerConfirmedTerms = true,
                borrowerConfirmedTerms = true,
                ownerConfirmedPayment = true,
                borrowerMarkedPaid = true,
                createdAt = now - 11 * DAY,
                updatedAt = now - 9 * DAY
            )
        )

        val bCompleted3 = dao.insertBooking(
            BookingEntity(
                bookingCode = "SS-2026-1043",
                listingId = lBooks,
                ownerId = uRohan,
                borrowerId = uPriya,
                rentalUnit = RentalUnit.WEEKLY.name,
                quantity = 2,
                startMillis = now - 14 * DAY,
                endMillis = now - 2 * DAY,
                agreedRentalPrice = 0,
                securityDeposit = 0,
                deliveryCharge = 0,
                totalAgreedAmount = 0,
                isFreeSharing = true,
                deliveryMode = DeliveryMode.SELF_PICKUP.name,
                pickupLocation = "Apt B-404, Pineview Residency, Baner",
                returnLocation = "Apt B-404, Pineview Residency, Baner",
                status = BookingStatus.COMPLETED.name,
                paymentStatus = PaymentStatus.NOT_REQUIRED.name,
                depositStatus = "NONE",
                ownerConfirmedTerms = true,
                borrowerConfirmedTerms = true,
                createdAt = now - 15 * DAY,
                updatedAt = now - 2 * DAY
            )
        )

        val bActive = dao.insertBooking(
            BookingEntity(
                bookingCode = "SS-2026-1044",
                listingId = lGuitar,
                ownerId = uRohan,
                borrowerId = uAarav,
                rentalUnit = RentalUnit.WEEKLY.name,
                quantity = 1,
                startMillis = now - 2 * DAY,
                endMillis = now + 5 * DAY,
                agreedRentalPrice = 1200,
                securityDeposit = 2000,
                deliveryCharge = 0,
                totalAgreedAmount = 1200,
                deliveryMode = DeliveryMode.SELF_PICKUP.name,
                pickupLocation = "Apt B-404, Pineview Residency, Baner",
                returnLocation = "Apt B-404, Pineview Residency, Baner",
                status = BookingStatus.ACTIVE_RENTAL.name,
                paymentStatus = PaymentStatus.PAYMENT_ARRANGED_DIRECTLY.name,
                depositStatus = "HELD_DIRECTLY",
                ownerConfirmedTerms = true,
                borrowerConfirmedTerms = true,
                borrowerMarkedPaid = true,
                createdAt = now - 4 * DAY,
                updatedAt = now - 2 * DAY
            )
        )

        val bNegotiating = dao.insertBooking(
            BookingEntity(
                bookingCode = "SS-2026-1045",
                listingId = lProjector,
                ownerId = uPriya,
                borrowerId = uVikram,
                rentalUnit = RentalUnit.DAILY.name,
                quantity = 2,
                startMillis = now + 3 * DAY,
                endMillis = now + 5 * DAY,
                agreedRentalPrice = 1350,
                securityDeposit = 2500,
                deliveryCharge = 200,
                totalAgreedAmount = 1550,
                deliveryMode = DeliveryMode.OWNER_DELIVERY.name,
                pickupLocation = "House 44, Clover Park, Viman Nagar",
                returnLocation = "Block C-109, Blue Ridge Flats, Hinjewadi",
                specialConditions = "Need HDMI adapter for studio jury screening.",
                status = BookingStatus.NEGOTIATING.name,
                paymentStatus = PaymentStatus.AWAITING_PAYMENT.name,
                ownerConfirmedTerms = false,
                borrowerConfirmedTerms = true,
                createdAt = now - 1 * DAY,
                updatedAt = now - 3 * HOUR
            )
        )

        val bDisputed = dao.insertBooking(
            BookingEntity(
                bookingCode = "SS-2026-1046",
                listingId = lTent,
                ownerId = uAarav,
                borrowerId = uVikram,
                rentalUnit = RentalUnit.DAILY.name,
                quantity = 2,
                startMillis = now - 6 * DAY,
                endMillis = now - 4 * DAY,
                agreedRentalPrice = 840,
                securityDeposit = 1500,
                deliveryCharge = 0,
                totalAgreedAmount = 840,
                deliveryMode = DeliveryMode.SELF_PICKUP.name,
                pickupLocation = "Flat 302, Cedar Court, Koregaon Park",
                returnLocation = "Flat 302, Cedar Court, Koregaon Park",
                status = BookingStatus.DISPUTED.name,
                paymentStatus = PaymentStatus.PAYMENT_DISPUTED.name,
                depositStatus = "DISPUTED",
                ownerConfirmedTerms = true,
                borrowerConfirmedTerms = true,
                ownerConfirmedPayment = true,
                borrowerMarkedPaid = true,
                createdAt = now - 8 * DAY,
                updatedAt = now - 1 * DAY
            )
        )

        // Offers for negotiating booking
        dao.insertOffer(
            RentalOfferEntity(
                bookingId = bNegotiating,
                proposerId = uVikram,
                proposerName = "Vikram Rao",
                proposerSide = "BORROWER",
                proposedUnit = RentalUnit.DAILY.name,
                proposedQuantity = 2,
                proposedPrice = 1200,
                proposedDeliveryCharge = 150,
                proposedDeposit = 2500,
                startMillis = now + 3 * DAY,
                endMillis = now + 5 * DAY,
                deliveryMode = DeliveryMode.OWNER_DELIVERY.name,
                pickupLocation = "House 44, Clover Park, Viman Nagar",
                returnLocation = "Blue Ridge Flats, Hinjewadi",
                note = "Student architecture review for 2 days — could we do ₹600/day?",
                status = OfferStatus.COUNTERED.name,
                createdAt = now - 18 * HOUR
            )
        )
        dao.insertOffer(
            RentalOfferEntity(
                bookingId = bNegotiating,
                proposerId = uPriya,
                proposerName = "Priya Subramanian",
                proposerSide = "OWNER",
                proposedUnit = RentalUnit.DAILY.name,
                proposedQuantity = 2,
                proposedPrice = 1350,
                proposedDeliveryCharge = 200,
                proposedDeposit = 2500,
                startMillis = now + 3 * DAY,
                endMillis = now + 5 * DAY,
                deliveryMode = DeliveryMode.OWNER_DELIVERY.name,
                pickupLocation = "House 44, Clover Park, Viman Nagar",
                returnLocation = "Blue Ridge Flats, Hinjewadi",
                note = "Happy to give a student discount at ₹1,350 total + ₹200 delivery. Includes USB-C to HDMI dongle.",
                status = OfferStatus.PENDING.name,
                createdAt = now - 3 * HOUR
            )
        )

        // Handover records for completed & active bookings
        dao.upsertHandover(
            HandoverRecordEntity(
                bookingId = bCompleted1,
                phase = "PICKUP",
                powerAndFunctionOk = true,
                exteriorCleanOk = true,
                accessoriesCompleteOk = true,
                serialOrIdentityVerified = true,
                conditionNotes = "Lens glass spotless, 2 batteries at 100%, shutter count 18,420.",
                photoEvidencePipe = "Front element inspection · Top LCD reading · Sling bag & charger",
                ownerConfirmed = true,
                borrowerConfirmed = true,
                ownerConfirmedAt = now - 18 * DAY,
                borrowerConfirmedAt = now - 18 * DAY
            )
        )
        dao.upsertHandover(
            HandoverRecordEntity(
                bookingId = bCompleted1,
                phase = "RETURN",
                powerAndFunctionOk = true,
                exteriorCleanOk = true,
                accessoriesCompleteOk = true,
                serialOrIdentityVerified = true,
                conditionNotes = "Returned on time in identical condition. Deposit returned directly.",
                photoEvidencePipe = "Return lens check · Accessories verified",
                ownerConfirmed = true,
                borrowerConfirmed = true,
                ownerConfirmedAt = now - 16 * DAY,
                borrowerConfirmedAt = now - 16 * DAY
            )
        )
        dao.upsertHandover(
            HandoverRecordEntity(
                bookingId = bActive,
                phase = "PICKUP",
                powerAndFunctionOk = true,
                exteriorCleanOk = true,
                accessoriesCompleteOk = true,
                serialOrIdentityVerified = true,
                conditionNotes = "All 6 strings fresh, clip-on tuner and capo inside front pocket.",
                photoEvidencePipe = "Headstock & frets · Spruce soundboard",
                ownerConfirmed = true,
                borrowerConfirmed = true,
                ownerConfirmedAt = now - 2 * DAY,
                borrowerConfirmedAt = now - 2 * DAY
            )
        )

        // Reviews (transaction-linked to completed bookings)
        dao.insertReview(
            ReviewEntity(
                bookingId = bCompleted1,
                listingId = lDslr,
                reviewerId = uMeera,
                revieweeId = uAarav,
                reviewerName = "Meera Nair",
                rating = 5,
                comment = "Immaculate camera kit and crystal-clear handover checklist. Aarav even shared recommended focus settings for indoor architectural shots.",
                createdAt = now - 15 * DAY
            )
        )
        dao.insertReview(
            ReviewEntity(
                bookingId = bCompleted1,
                listingId = lDslr,
                reviewerId = uAarav,
                revieweeId = uMeera,
                reviewerName = "Aarav Kulkarni",
                rating = 5,
                comment = "Punctual pickup and return. Gear came back clean and neatly packed with charged batteries.",
                createdAt = now - 15 * DAY + HOUR
            )
        )
        dao.insertReview(
            ReviewEntity(
                bookingId = bCompleted2,
                listingId = lDrill,
                reviewerId = uRohan,
                revieweeId = uMeera,
                reviewerName = "Rohan Deshmukh",
                rating = 5,
                comment = "Saved me buying a ₹7,000 drill for four wall mounts. Every steel bit was sharp and labeled.",
                createdAt = now - 9 * DAY
            )
        )
        dao.insertReview(
            ReviewEntity(
                bookingId = bCompleted3,
                listingId = lBooks,
                reviewerId = uPriya,
                revieweeId = uRohan,
                reviewerName = "Priya Subramanian",
                rating = 5,
                comment = "Such a generous free community library set. All four design hardcovers were in pristine shape.",
                createdAt = now - 2 * DAY
            )
        )

        // Sample Dispute (for Admin Review queue)
        dao.insertDispute(
            DisputeEntity(
                bookingId = bDisputed,
                reporterId = uAarav,
                reportedUserId = uVikram,
                category = DisputeCategory.DAMAGED_ITEM.name,
                description = "One aluminum rainfly pole segment returned slightly bent and tent sack was damp. Requesting mutual review on ₹350 replacement pole section from security deposit.",
                evidencePipe = "Return pole bend note · Pickup clean checklist reference",
                status = DisputeStatus.OPEN.name,
                createdAt = now - 1 * DAY
            )
        )

        // Sample Support Ticket (for Admin Support panel)
        val t1 = dao.insertTicket(
            SupportTicketEntity(
                ticketCode = "SUP-4012",
                userId = uVikram,
                subject = "Question about direct security deposit return timeline",
                category = "Payment Help",
                description = "How long should an owner take to return a direct UPI deposit once a tent pole repair estimate is confirmed?",
                relatedBookingId = bDisputed,
                priority = TicketPriority.HIGH.name,
                status = TicketStatus.OPEN.name,
                createdAt = now - 12 * HOUR,
                updatedAt = now - 12 * HOUR
            )
        )
        dao.insertSupportMessage(
            SupportMessageEntity(
                ticketId = t1,
                senderId = uVikram,
                senderName = "Vikram Rao",
                isStaff = false,
                body = "Hi team, I agreed to cover the fair spare pole cost if verified with a receipt. Could you guide us on closing the booking cleanly?",
                createdAt = now - 12 * HOUR
            )
        )

        // Sample Report on a listing
        dao.insertReport(
            ReportEntity(
                targetType = "LISTING",
                targetId = lOtherSewing,
                reporterId = uRohan,
                reason = "Awaiting moderator check — new listing verification.",
                status = "OPEN",
                createdAt = now - 20 * HOUR
            )
        )

        // ── 5. Seed FAQ Articles across all 10 Help & Support topics ──────────────────────────────
        val faqs = listOf(
            Triple("Getting Started", "How does SHARESPACE work?", "List unused belongings in minutes or discover nearby items to borrow for free or rent at hourly, daily, weekly, or monthly INR rates. Every member can act as both owner and borrower."),
            Triple("Getting Started", "Which cities are currently supported?", "SHARESPACE launches first in Pune with multi-city data architecture ready to expand across Mumbai, Delhi NCR, Bengaluru, Hyderabad, and Chennai."),
            Triple("Listing Help", "How should I set prices for my listing?", "Enable only the rental durations that suit your item — for instance, hourly and daily for power tools, or daily and weekly for cameras. Use the built-in Smart Price Helper to compare real medians from active local listings."),
            Triple("Listing Help", "Can I share items completely for free?", "Yes. Toggle Sharing Type to Free Sharing when creating a listing. Free listings display zero rental fee and mark payments as Not Required."),
            Triple("Rental Help", "How does booking conflict prevention work?", "Once a booking reaches Confirmed or Active status, those exact date and hour windows are locked in the database so overlapping requests on the same resource are blocked automatically."),
            Triple("Negotiation Help", "Does sending a chat message confirm a rental?", "No. Chat messages never automatically confirm a booking. A rental becomes Confirmed only when both parties accept the structured offer terms and availability is verified."),
            Triple("Negotiation Help", "Can I propose a different pickup location or price?", "Yes. Inside the Negotiation Center, borrowers and owners can send structured counteroffers adjusting price, dates, duration unit, delivery mode, pickup point, and return point while keeping full versioned offer history."),
            Triple("Payment Help", "Does SHARESPACE collect online card or Razorpay payments?", "No. At launch, SHARESPACE does not collect online payments or store card details. Members record agreed INR terms in the app and settle directly (cash or UPI). Manual payment confirmations are explicitly labeled as self-reported rather than independently verified."),
            Triple("Refund & Cancellation", "How do cancellations and deposits work?", "Before pickup, either party can cancel with a documented reason in the booking timeline. Security deposits are handled directly between owner and borrower and should be returned upon completed return condition check."),
            Triple("Pickup & Return", "When is my exact street address shared?", "During browsing, only your approximate neighborhood zone is visible. Your exact pickup and return addresses are unlocked exclusively for authorized booking participants after confirmation."),
            Triple("Safety Guidelines", "What should I check during handover?", "Complete the in-app Pickup Condition Checklist together before handing over the item: verify function, exterior state, included accessories, and attach reference condition notes or photos. Both owner and borrower tap Confirm."),
            Triple("Safety Guidelines", "What if an item is returned damaged or late?", "Open a Dispute directly from the Booking Details screen with condition evidence. Platform admins review the agreed terms, pickup/return records, and conversation before recording a fair resolution — users are never automatically penalized on unverified claims."),
            Triple("Account Help", "How are Super Admin and Admin roles secured?", "Public registration always assigns the Member role. There are no hardcoded admin passwords; the platform owner claims Super Admin once through the first-run bootstrap setup and manages elevated roles exclusively from the Super Admin Control Center.")
        )
        faqs.forEachIndexed { idx, (cat, q, a) ->
            dao.insertFaq(FaqArticleEntity(category = cat, question = q, answer = a, sortOrder = idx + 1))
        }

        // ── 6. Seed Platform Settings ─────────────────────────────────────────────────────────────
        val settings = listOf(
            PlatformSettingEntity("brand_name", "SHARESPACE", "Platform Brand Name", "Displayed across navigation, agreements, and receipts."),
            PlatformSettingEntity("brand_tagline", "Access more. Own less.", "Platform Tagline", "Primary editorial identity line."),
            PlatformSettingEntity("primary_city", "Pune", "Primary Launch City", "Default city filter during discovery (multi-city enabled)."),
            PlatformSettingEntity("currency_code", "INR (₹)", "Currency", "Initial marketplace pricing currency."),
            PlatformSettingEntity("future_service_fee_pct", "0", "Future Service Fee (%)", "Configured for future online checkout. Currently 0% — no online collection."),
            PlatformSettingEntity("require_listing_moderation", "false", "Listing Pre-Moderation", "When true, new member listings enter Pending Review before going live."),
            PlatformSettingEntity("cancellation_policy", "Free cancellation up to 12 hours before confirmed pickup. Late cancellations are logged on the booking timeline.", "Cancellation Policy", "Displayed on item booking summaries and Help Center."),
            PlatformSettingEntity("rental_guidelines", "Inspect item condition together at pickup and return. Confirm terms through structured offers rather than chat.", "Community Rental Guidelines", "Core rules shown on listing creation and booking confirmation."),
            PlatformSettingEntity("announcement_banner", "", "Global Announcement Banner", "Optional notice shown softly at the top of Discover when non-empty.")
        )
        settings.forEach { dao.upsertSetting(it) }

        // ── 7. Initial System Audit Entry ─────────────────────────────────────────────────────────
        dao.insertAuditLog(
            AuditLogEntity(
                adminId = 0L,
                adminEmail = "system@sharespace.local",
                action = "DATABASE_INITIALIZED",
                affectedResource = "platform",
                resourceId = "v1",
                previousValue = "empty",
                updatedValue = "12 categories, 13 listings, 6 sample bookings seeded",
                createdAt = now - 30 * DAY
            )
        )
    }
}
