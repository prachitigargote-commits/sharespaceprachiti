# SHARESPACE — Hyperlocal Resource-Sharing & Rental Marketplace

*"Access more. Own less."*

SHARESPACE is a native Android hyperlocal marketplace built with Kotlin, Jetpack Compose, and an ACID relational Room (SQLite) database. Launched for Pune in INR (`₹`) and designed for multi-city growth, it supports both **free community sharing** and **paid rentals** across **hourly, daily, weekly, and monthly** durations.

## Key Capabilities

- **Interactive 3D Hero Stage**: Perspective showcase of 7 shareable everyday objects with drag-to-tilt physics, ambient breathing animation (respects Reduced Motion), live Room catalog pricing, and a static 2D preview toggle.
- **Discovery & Smart Search**: 12 seeded categories, natural-language local search parser, sort/filter sheet (neighborhood, condition, max INR rate, free-only, available-now), map preview toggle, Recently Viewed & Trending rails.
- **Flexible Listings & Media**: Full 18-field Create/Edit Listing flow, Android Photo Picker integration (`PickMultipleVisualMedia`) + 6 bundled studio product photographs + 6 bespoke vector renders, plus local Smart Listing Helpers (category suggestion, description drafting, median-based INR pricing).
- **Overlap-Safe Bookings & 13-Stage Lifecycle**: Supports hourly (with exact start hour), daily, weekly, and monthly bookings with automatic SQL overlap conflict prevention against confirmed/active bookings.
- **Smart Offer Negotiation**: Structured counteroffers (rate, delivery fee, unit, duration, pickup/return locations, dates, notes), full chronological offer history, and a local Smart Negotiation Helper that **never** auto-sends or auto-accepts offers. Chat never auto-confirms bookings.
- **Location Privacy**: Public listings display only an approximate ~600m neighborhood zone. Exact street addresses, route lines, Haversine distance, and travel ETA unlock strictly for authorized participants after booking confirmation.
- **Direct Payment Tracking (No Online Card Collection)**: Online payment gateways are intentionally disabled at launch. Members arrange agreed INR fees and refundable deposits directly via UPI or cash, logged with explicit **self-reported** status badges. A `razorpayOrderId` schema column is reserved for future integration.
- **Dual-Party Handover Checklists**: Pickup and return condition verification (power/function, exterior, accessories, serial/ID), photo/evidence attachments, notes, and dual owner/borrower confirmation timestamps.
- **Evidence-Based Disputes & Help Center**: Structured dispute reporting without automatic penalties, 10-topic searchable FAQ library, and a tracked support ticket system with private internal staff notes.
- **Transaction-Linked Reviews**: Ratings and written reviews can only be submitted after a booking reaches `COMPLETED` status, automatically updating member averages.
- **Dedicated 12-Section Super Admin Control Center**: Separate dark midnight-navy console featuring Overview (18 real-time Room DB KPIs), Users & Role Management, Listing Moderation + Automated Risk Flags + Reports Queue, Read-Only Bookings Audit, Payments Ledger + CSV Export, Disputes Resolution, Support Desk, Compose Canvas Analytics Charts, Categories, FAQs, Platform Settings, and Append-Only Audit Logs.

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose (Material 3, Edge-to-Edge), Coil Compose
- **Database**: Room (SQLite) with KSP annotation processing — 18 normalized relational tables (`sharespace_v1.db`)
- **Security**: `PBKDF2WithHmacSHA256` (120,000 iterations, 16-byte `SecureRandom` salt, constant-time verification), in-memory session state, repository-layer RBAC & ownership guards, locked sample community profiles

## Security & First-Run Super Admin Setup

- **No hardcoded admin passwords exist anywhere in the codebase.**
- Public sign-ups always receive the `USER` (`Member`) role.
- On first launch, tap **Owner setup** (on the Sign In screen or Home footer) to claim the one-time **Super Admin** account (assigned exclusively to `nishaantwayal@gmail.com`). Once claimed, the bootstrap flow **locks permanently** inside the database.
- Seeded demo community profiles use an unusable `LOCKED` hash marker and cannot be signed into.

## Building & Running Locally

```bash
./gradlew assembleDebug
```

## Future Cloud & Third-Party Integration Roadmap

1. **Cloud Sync / Backend Migration**: Swap `ShareSpaceRepository` DAO calls for a remote PostgreSQL/Supabase or Firebase Firestore backend with server-verified JWT sessions.
2. **Razorpay Online Payments**: Connect the reserved `bookings.razorpayOrderId` column to server-side order creation and webhook verification before replacing self-reported payment statuses.
3. **Google Maps SDK**: Replace `NeighborhoodMapCanvas` with live interactive Maps SDK tiles while keeping the post-confirmation exact-address gate enforced server-side.
4. **Cloud AI Assistant**: Upgrade `SmartAssistantService` to call a server-proxied Gemini endpoint while retaining explicit user confirmation on all offers and messages.

## Known Launch Limitations

- All data is stored locally on-device in SQLite (no cross-device cloud sync because cloud backend provisioning was skipped).
- Email verification is a local status flag; no outbound SMTP/SMS verification or government KYC runs at launch.
- Payments are settled directly between peers and tracked as self-reported entries.
