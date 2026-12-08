import http from 'node:http';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const IS_DEV_PROXY = Boolean(process.env.CONTROL_PLANE_PORT || process.env.NGINX_PORT);
const PORT = Number(
  process.env.SHARESPACE_PORT ||
    (IS_DEV_PROXY ? (process.env.DEFAULT_APP_PORT || 3000) : (process.env.PORT || 3000))
);
const WEB_DIR = path.join(__dirname, 'web');
const MEDIA_DIRS = [
  path.join(__dirname, 'app', 'src', 'main', 'res', 'drawable'),
  path.join(__dirname, 'web', 'media'),
  path.join(__dirname, 'dist', 'media'),
];
const APK_PATH = path.join(__dirname, '.build-outputs', 'app-debug.apk');
let DATA_DIR = path.join(__dirname, '.data');
let DATA_FILE = path.join(DATA_DIR, 'sharespace.json');

const LOCKED_HASH = 'LOCKED_DEMO_PROFILE_NO_LOGIN';
const DESIGNATED_OWNER_EMAIL = String(process.env.SUPER_ADMIN_EMAIL || 'nishaantwayal@gmail.com').trim().toLowerCase();
const PBKDF2_ITERS = 120000;
const DAY_MS = 86_400_000;
const HOUR_MS = 3_600_000;

const MEDIA_MAP = Object.freeze({
  photo_dslr: 'listing_dslr_camera_1796700147286.jpg',
  photo_laptop: 'listing_laptop_pro_1796700149837.jpg',
  photo_drill: 'listing_cordless_drill_1796700149743.jpg',
  photo_headphones: 'listing_headphones_1796700150507.jpg',
  photo_guitar: 'listing_acoustic_guitar_1796700151215.jpg',
  photo_tent: 'listing_camping_tent_1796700152601.jpg',
  brand_logo: 'sharespace_brand_logo_1796707155461.jpg',
});

const BLOCKING_STATUSES = new Set([
  'CONFIRMED', 'READY_FOR_PICKUP', 'PICKED_UP', 'ACTIVE_RENTAL', 'RETURN_PENDING',
]);
const REVEAL_STATUSES = new Set([
  'CONFIRMED', 'READY_FOR_PICKUP', 'PICKED_UP', 'ACTIVE_RENTAL', 'RETURN_PENDING', 'RETURNED', 'COMPLETED', 'DISPUTED',
]);
const UNIT_MS = { HOURLY: HOUR_MS, DAILY: DAY_MS, WEEKLY: 7 * DAY_MS, MONTHLY: 30 * DAY_MS };

// ── Security: PBKDF2-HMAC-SHA256 + opaque server-side sessions ──────────────────────────────────

function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString('hex');
  const hash = crypto.pbkdf2Sync(password, salt, PBKDF2_ITERS, 32, 'sha256').toString('hex');
  return `pbkdf2$${PBKDF2_ITERS}$${salt}$${hash}`;
}

function verifyPassword(password, stored) {
  if (!stored || stored === LOCKED_HASH) return false;
  const parts = String(stored).split('$');
  if (parts.length !== 4 || parts[0] !== 'pbkdf2') return false;
  const iters = Number(parts[1]);
  if (!Number.isFinite(iters) || iters < 10000) return false;
  const derived = crypto.pbkdf2Sync(password, parts[2], iters, 32, 'sha256');
  const expected = Buffer.from(parts[3], 'hex');
  if (derived.length !== expected.length) return false;
  return crypto.timingSafeEqual(derived, expected);
}

function validatePassword(pw) {
  if (typeof pw !== 'string' || pw.length < 8) return 'Password must be at least 8 characters.';
  if (!/[A-Za-z]/.test(pw) || !/[0-9]/.test(pw)) return 'Password must contain letters and at least one number.';
  return null;
}

function validateEmail(email) {
  return typeof email === 'string' && /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim());
}

function initialsOf(name) {
  const parts = String(name || '').trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return 'SS';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

const sessions = new Map(); // token -> { userId, createdAt }

function createSession(userId) {
  const token = crypto.randomBytes(32).toString('hex');
  sessions.set(token, { userId, createdAt: Date.now() });
  return token;
}

function getSessionUser(req, db) {
  let token = null;
  const auth = req.headers.authorization;
  if (auth && auth.startsWith('Bearer ')) token = auth.slice(7).trim();
  if (!token && req.headers.cookie) {
    const m = req.headers.cookie.match(/(?:^|;\s*)ss_session=([a-f0-9]{64})/);
    if (m) token = m[1];
  }
  if (!token) return null;
  const sess = sessions.get(token);
  if (!sess) return null;
  const user = db.users.find((u) => u.id === sess.userId);
  if (!user || user.isSuspended) return null;
  return { user, token };
}

// ── Seed Data (mirrors Room ShareSpaceDatabase.kt) ──────────────────────────────────────────────

function buildSeedDb() {
  const now = Date.now();
  return {
    seq: {
      users: 6, categories: 13, listings: 14, bookings: 7, offers: 4, handovers: 5,
      messages: 5, notifications: 4, reviews: 5, disputes: 2, tickets: 2, supportMessages: 3,
      faqs: 14, reports: 2, auditLogs: 2,
    },
    users: [
      { id: 1, name: 'Ananya Rao', email: 'ananya.rao@demo.sharespace.local', passwordHash: LOCKED_HASH, phone: '', city: 'Pune', approxLocation: 'Koregaon Park', bio: 'Documentary photographer sharing lenses, audio kits, and weekend camping gear.', role: 'USER', emailVerified: true, identityVerificationStatus: 'UNVERIFIED', isSuspended: false, suspensionReason: '', rating: 4.9, reviewCount: 2, completedRentals: 8, avatarInitials: 'AR', resetCode: null, memberSince: now - 160 * DAY_MS },
      { id: 2, name: 'Rohan Kulkarni', email: 'rohan.k@demo.sharespace.local', passwordHash: LOCKED_HASH, phone: '', city: 'Pune', approxLocation: 'Kothrud', bio: 'Product designer & woodworker lending Bosch tools, studio displays, and design books.', role: 'USER', emailVerified: true, identityVerificationStatus: 'UNVERIFIED', isSuspended: false, suspensionReason: '', rating: 4.8, reviewCount: 1, completedRentals: 6, avatarInitials: 'RK', resetCode: null, memberSince: now - 135 * DAY_MS },
      { id: 3, name: 'Meera Nair', email: 'meera.nair@demo.sharespace.local', passwordHash: LOCKED_HASH, phone: '', city: 'Pune', approxLocation: 'Baner', bio: 'Classical guitarist and coffee enthusiast sharing instruments & home espresso tools.', role: 'USER', emailVerified: true, identityVerificationStatus: 'UNVERIFIED', isSuspended: false, suspensionReason: '', rating: 5.0, reviewCount: 1, completedRentals: 5, avatarInitials: 'MN', resetCode: null, memberSince: now - 95 * DAY_MS },
      { id: 4, name: 'Karthik Menon', email: 'karthik.m@demo.sharespace.local', passwordHash: LOCKED_HASH, phone: '', city: 'Pune', approxLocation: 'Viman Nagar', bio: 'Cyclist and weekend Sahyadri trekkers club organizer in East Pune.', role: 'USER', emailVerified: false, identityVerificationStatus: 'UNVERIFIED', isSuspended: false, suspensionReason: '', rating: 0, reviewCount: 0, completedRentals: 3, avatarInitials: 'KM', resetCode: null, memberSince: now - 52 * DAY_MS },
      { id: 5, name: 'Divya Sharma', email: 'divya.s@demo.sharespace.local', passwordHash: LOCKED_HASH, phone: '', city: 'Pune', approxLocation: 'Hinjewadi', bio: 'Event host sharing projectors, folding oak tables, and study libraries free.', role: 'USER', emailVerified: true, identityVerificationStatus: 'UNVERIFIED', isSuspended: false, suspensionReason: '', rating: 0, reviewCount: 0, completedRentals: 4, avatarInitials: 'DS', resetCode: null, memberSince: now - 28 * DAY_MS },
    ],
    categories: [
      { id: 1, slug: 'cameras', name: 'Cameras & Photo', subcategoriesCsv: 'DSLR, Mirrorless, Lenses, Tripods, Gimbals', description: 'Camera bodies, prime lenses, lighting, and rigs.', sortOrder: 1, isActive: true },
      { id: 2, slug: 'electronics', name: 'Electronics & Tech', subcategoriesCsv: 'Laptops, Headphones, Monitors, Tablets, Speakers', description: 'Workstations, studio headphones, and displays.', sortOrder: 2, isActive: true },
      { id: 3, slug: 'tools', name: 'Tools & DIY', subcategoriesCsv: 'Drills, Hand Tools, Ladders, Laser Levels, Saws', description: 'Power drills, repair kits, and workshop gear.', sortOrder: 3, isActive: true },
      { id: 4, slug: 'music', name: 'Musical Instruments', subcategoriesCsv: 'Guitars, Keyboards, MIDI, Microphones, Amps', description: 'Acoustic instruments and recording gear.', sortOrder: 4, isActive: true },
      { id: 5, slug: 'travel', name: 'Camping & Travel', subcategoriesCsv: 'Tents, Backpacks, Sleeping Bags, Luggage', description: 'Weekend trek kits and hardshell luggage.', sortOrder: 5, isActive: true },
      { id: 6, slug: 'books', name: 'Books & Study', subcategoriesCsv: 'Design, Tech, Exam Prep, Fiction, Architecture', description: 'Curated community reading and textbook bundles.', sortOrder: 6, isActive: true },
      { id: 7, slug: 'events', name: 'Events & AV', subcategoriesCsv: 'Projectors, Screens, Lighting, PA Systems', description: 'Home cinema projectors and event setups.', sortOrder: 7, isActive: true },
      { id: 8, slug: 'mobility', name: 'Cycles & Mobility', subcategoriesCsv: 'Hybrid Bikes, Helmets, Bike Racks, Scooters', description: 'Urban bicycles and cycling accessories.', sortOrder: 8, isActive: true },
      { id: 9, slug: 'appliances', name: 'Kitchen & Home', subcategoriesCsv: 'Espresso, Vacuums, Steamers, Purifiers, Mixers', description: 'Specialty coffee gear and home appliances.', sortOrder: 9, isActive: true },
      { id: 10, slug: 'sports', name: 'Sports & Fitness', subcategoriesCsv: 'Badminton, Tennis, Kettlebells, Yoga, Cricket', description: 'Racquet sets and home fitness equipment.', sortOrder: 10, isActive: true },
      { id: 11, slug: 'furniture', name: 'Furniture & Decor', subcategoriesCsv: 'Folding Tables, Chairs, Standing Desks, Shelving', description: 'Extra seating and pop-up workspace tables.', sortOrder: 11, isActive: true },
      { id: 12, slug: 'other', name: 'Craft & Specialty', subcategoriesCsv: 'Sewing, Soldering, Pet Carriers, Kits', description: 'Occasional household and hobby kits.', sortOrder: 12, isActive: true },
    ],
    listings: [
      { id: 1, ownerId: 1, categoryId: 1, subcategory: 'DSLR', itemName: 'Canon EOS 90D DSLR + 50mm f/1.8', description: 'Clean APS-C DSLR body paired with sharp 50mm prime, two LP-E6N batteries, charger, 64GB SD card, and weather-resistant sling bag.', brand: 'Canon', condition: 'LIKE_NEW', city: 'Pune', approxLocation: 'Koregaon Park, Lane 6', exactPickupAddress: 'Apt 302, Palm Grove, Lane 6, Koregaon Park, Pune 411001', exactReturnAddress: 'Apt 302, Palm Grove, Lane 6, Koregaon Park, Pune 411001', latitude: 18.5362, longitude: 73.8940, sharingType: 'PAID', supportsHourly: true, supportsDaily: true, supportsWeekly: true, supportsMonthly: false, priceHourly: 280, priceDaily: 1150, priceWeekly: 5400, priceMonthly: 0, securityDeposit: 4000, deliveryAvailable: true, deliveryCharge: 180, usageRules: 'Use provided lens cap between shoots. Keep dry during monsoon.', additionalInstructions: 'Shutter count verified together during pickup checklist.', imageKey: 'photo_dslr', extraImages: [], status: 'ACTIVE', isAvailableNow: true, isFeatured: true, isTrending: true, viewCount: 142, moderationNote: '', createdAt: now - 38 * DAY_MS },
      { id: 2, ownerId: 2, categoryId: 2, subcategory: 'Laptops', itemName: 'MacBook Pro 14" M3 (16GB / 512GB)', description: 'Space Black MacBook Pro ideal for short sprints, video editing, or presentations. Includes 67W USB-C charger and sleeve. Clean guest profile pre-configured.', brand: 'Apple', condition: 'LIKE_NEW', city: 'Pune', approxLocation: 'Kothrud, Mayur Colony', exactPickupAddress: 'No. 48, Mayur Colony, Kothrud, Pune 411038', exactReturnAddress: 'No. 48, Mayur Colony, Kothrud, Pune 411038', latitude: 18.5074, longitude: 73.8077, sharingType: 'PAID', supportsHourly: true, supportsDaily: true, supportsWeekly: true, supportsMonthly: true, priceHourly: 350, priceDaily: 1450, priceWeekly: 6800, priceMonthly: 18500, securityDeposit: 8000, deliveryAvailable: false, deliveryCharge: 0, usageRules: 'No liquids near keyboard. Sign out of accounts before return.', additionalInstructions: 'Inspect screen & battery cycles together at pickup.', imageKey: 'photo_laptop', extraImages: [], status: 'ACTIVE', isAvailableNow: true, isFeatured: true, isTrending: true, viewCount: 189, moderationNote: '', createdAt: now - 31 * DAY_MS },
      { id: 3, ownerId: 2, categoryId: 3, subcategory: 'Drills', itemName: 'Bosch 18V Brushless Cordless Drill Kit', description: 'Heavy-duty impact drill with two 2.0Ah Li-ion batteries, rapid charger, and 24-piece masonry, wood, and metal bit set in hard carry case.', brand: 'Bosch', condition: 'EXCELLENT', city: 'Pune', approxLocation: 'Kothrud, Paud Rd', exactPickupAddress: 'Studio B, Ideal Colony, Paud Road, Kothrud, Pune 411038', exactReturnAddress: 'Studio B, Ideal Colony, Paud Road, Kothrud, Pune 411038', latitude: 18.5105, longitude: 73.8124, sharingType: 'PAID', supportsHourly: true, supportsDaily: true, supportsWeekly: true, supportsMonthly: false, priceHourly: 120, priceDaily: 340, priceWeekly: 1500, priceMonthly: 0, securityDeposit: 1200, deliveryAvailable: true, deliveryCharge: 100, usageRules: 'Wear safety glasses when drilling masonry. Wipe dust off chuck.', additionalInstructions: 'Verify all 24 bits in organizer tray at handover.', imageKey: 'photo_drill', extraImages: [], status: 'ACTIVE', isAvailableNow: true, isFeatured: true, isTrending: true, viewCount: 118, moderationNote: '', createdAt: now - 25 * DAY_MS },
      { id: 4, ownerId: 1, categoryId: 2, subcategory: 'Headphones', itemName: 'Sony WH-1000XM5 Studio Headphones', description: 'Reference active noise-cancelling headphones with travel case, airplane adapter, and braided 3.5mm studio cable. Ear pads sanitized after each rental.', brand: 'Sony', condition: 'EXCELLENT', city: 'Pune', approxLocation: 'Kalyani Nagar', exactPickupAddress: 'Apt 302, Palm Grove, Lane 6, Koregaon Park, Pune 411001', exactReturnAddress: 'Apt 302, Palm Grove, Lane 6, Koregaon Park, Pune 411001', latitude: 18.5463, longitude: 73.9033, sharingType: 'PAID', supportsHourly: true, supportsDaily: true, supportsWeekly: true, supportsMonthly: false, priceHourly: 90, priceDaily: 290, priceWeekly: 1350, priceMonthly: 0, securityDeposit: 1500, deliveryAvailable: false, deliveryCharge: 0, usageRules: 'Store in hardshell case when travelling.', additionalInstructions: 'Delivered at 100% battery with USB-C cable.', imageKey: 'photo_headphones', extraImages: [], status: 'ACTIVE', isAvailableNow: true, isFeatured: true, isTrending: false, viewCount: 94, moderationNote: '', createdAt: now - 22 * DAY_MS },
      { id: 5, ownerId: 3, categoryId: 4, subcategory: 'Guitars', itemName: 'Yamaha FG800 Solid Spruce Acoustic Guitar', description: 'Warm dreadnought acoustic guitar with freshly strung Elixir phosphor bronze strings, padded gig bag, clip-on tuner, and brass capo.', brand: 'Yamaha', condition: 'EXCELLENT', city: 'Pune', approxLocation: 'Baner High Street', exactPickupAddress: 'House 214, High Street Lane, Baner, Pune 411045', exactReturnAddress: 'House 214, High Street Lane, Baner, Pune 411045', latitude: 18.5590, longitude: 73.7868, sharingType: 'PAID', supportsHourly: false, supportsDaily: true, supportsWeekly: true, supportsMonthly: true, priceHourly: 0, priceDaily: 260, priceWeekly: 1200, priceMonthly: 3200, securityDeposit: 1800, deliveryAvailable: true, deliveryCharge: 120, usageRules: 'Avoid direct sunlight and extreme humidity.', additionalInstructions: 'Check neck finish and tuner battery together.', imageKey: 'photo_guitar', extraImages: [], status: 'ACTIVE', isAvailableNow: true, isFeatured: true, isTrending: true, viewCount: 109, moderationNote: '', createdAt: now - 19 * DAY_MS },
      { id: 6, ownerId: 4, categoryId: 5, subcategory: 'Tents', itemName: 'Quechua MH100 3-Person Waterproof Tent', description: 'Easy-pitch dome tent ideal for Lonavala, Pawna Lake, or Rajmachi weekends. Includes rainfly, pegs, guy lines, and insulated groundsheet.', brand: 'Quechua', condition: 'GOOD', city: 'Pune', approxLocation: 'Viman Nagar', exactPickupAddress: 'No. 19, Clover Park, Viman Nagar, Pune 411014', exactReturnAddress: 'No. 19, Clover Park, Viman Nagar, Pune 411014', latitude: 18.5679, longitude: 73.9143, sharingType: 'PAID', supportsHourly: false, supportsDaily: true, supportsWeekly: true, supportsMonthly: false, priceHourly: 0, priceDaily: 380, priceWeekly: 1750, priceMonthly: 0, securityDeposit: 1500, deliveryAvailable: false, deliveryCharge: 0, usageRules: 'Shake out sand and dry completely before packing.', additionalInstructions: '12 aluminum pegs included in red pouch.', imageKey: 'photo_tent', extraImages: [], status: 'ACTIVE', isAvailableNow: true, isFeatured: true, isTrending: false, viewCount: 83, moderationNote: '', createdAt: now - 17 * DAY_MS },
      { id: 7, ownerId: 2, categoryId: 6, subcategory: 'Design', itemName: 'Swiss Typography & UI Systems Book Bundle', description: 'Curated stack of 4 hardcover design & architecture books including Grid Systems, Thinking with Type, and Dieter Rams retrospective. Shared free with neighbors.', brand: 'Lars Müller / Princeton', condition: 'EXCELLENT', city: 'Pune', approxLocation: 'Aundh, ITI Road', exactPickupAddress: 'No. 48, Mayur Colony, Kothrud, Pune 411038', exactReturnAddress: 'No. 48, Mayur Colony, Kothrud, Pune 411038', latitude: 18.5580, longitude: 73.8075, sharingType: 'FREE', supportsHourly: false, supportsDaily: true, supportsWeekly: true, supportsMonthly: false, priceHourly: 0, priceDaily: 0, priceWeekly: 0, priceMonthly: 0, securityDeposit: 0, deliveryAvailable: false, deliveryCharge: 0, usageRules: 'Please no highlighting, dog-earing, or annotations.', additionalInstructions: 'Happy to lend for up to 2 weeks free.', imageKey: 'vector_books', extraImages: [], status: 'ACTIVE', isAvailableNow: true, isFeatured: false, isTrending: true, viewCount: 77, moderationNote: '', createdAt: now - 15 * DAY_MS },
      { id: 8, ownerId: 5, categoryId: 7, subcategory: 'Projectors', itemName: 'BenQ Full HD Portable LED Projector', description: '1080p home cinema & terrace screening projector with HDMI cable, tripod mount, built-in Bluetooth speaker, and remote control.', brand: 'BenQ', condition: 'LIKE_NEW', city: 'Pune', approxLocation: 'Hinjewadi Phase 1', exactPickupAddress: 'Tower C-704, Blue Ridge, Hinjewadi Phase 1, Pune 411057', exactReturnAddress: 'Tower C-704, Blue Ridge, Hinjewadi Phase 1, Pune 411057', latitude: 18.5793, longitude: 73.7389, sharingType: 'PAID', supportsHourly: true, supportsDaily: true, supportsWeekly: true, supportsMonthly: false, priceHourly: 220, priceDaily: 750, priceWeekly: 3400, priceMonthly: 0, securityDeposit: 3000, deliveryAvailable: true, deliveryCharge: 150, usageRules: 'Let cooling fan finish 2 minutes before unplugging.', additionalInstructions: 'Bring HDMI dongle if using USB-C laptop.', imageKey: 'vector_projector', extraImages: [], status: 'ACTIVE', isAvailableNow: true, isFeatured: false, isTrending: true, viewCount: 101, moderationNote: '', createdAt: now - 13 * DAY_MS },
      { id: 9, ownerId: 4, categoryId: 8, subcategory: 'Hybrid Bikes', itemName: 'Triban RC100 Urban Hybrid Bicycle (M)', description: 'Lightweight aluminum frame commuter bicycle fitted with puncture-resistant tires, USB front/rear lights, U-lock, and helmet.', brand: 'Decathlon Triban', condition: 'GOOD', city: 'Pune', approxLocation: 'Viman Nagar, Symbiosis Rd', exactPickupAddress: 'No. 19, Clover Park, Viman Nagar, Pune 411014', exactReturnAddress: 'No. 19, Clover Park, Viman Nagar, Pune 411014', latitude: 18.5656, longitude: 73.9098, sharingType: 'PAID', supportsHourly: true, supportsDaily: true, supportsWeekly: true, supportsMonthly: true, priceHourly: 100, priceDaily: 390, priceWeekly: 1800, priceMonthly: 4800, securityDeposit: 2500, deliveryAvailable: false, deliveryCharge: 0, usageRules: 'Always lock frame to fixed pole. Rider height 5\'5"–5\'11".', additionalInstructions: 'Tires pumped to 65 PSI before pickup.', imageKey: 'vector_bicycle', extraImages: [], status: 'ACTIVE', isAvailableNow: true, isFeatured: false, isTrending: false, viewCount: 64, moderationNote: '', createdAt: now - 11 * DAY_MS },
      { id: 10, ownerId: 3, categoryId: 9, subcategory: 'Espresso', itemName: 'Flair Pro 2 Manual Lever Espresso Press', description: 'Complete manual espresso kit with pressure gauge, stainless tamper, dosing funnel, travel case, and Timemore C2 burr hand grinder.', brand: 'Flair Espresso', condition: 'LIKE_NEW', city: 'Pune', approxLocation: 'Balewadi High Street', exactPickupAddress: 'House 214, High Street Lane, Baner, Pune 411045', exactReturnAddress: 'House 214, High Street Lane, Baner, Pune 411045', latitude: 18.5712, longitude: 73.7764, sharingType: 'PAID', supportsHourly: false, supportsDaily: true, supportsWeekly: true, supportsMonthly: false, priceHourly: 0, priceDaily: 320, priceWeekly: 1400, priceMonthly: 0, securityDeposit: 2000, deliveryAvailable: false, deliveryCharge: 0, usageRules: 'Rinse chamber with warm water only — no dishwashers.', additionalInstructions: 'Great way to test manual espresso before buying one.', imageKey: 'vector_espresso', extraImages: [], status: 'ACTIVE', isAvailableNow: true, isFeatured: false, isTrending: false, viewCount: 58, moderationNote: '', createdAt: now - 9 * DAY_MS },
      { id: 11, ownerId: 4, categoryId: 10, subcategory: 'Badminton', itemName: 'Yonex Graphite Badminton Pair + Shuttles', description: 'Two balanced carbon-graphite racquets with fresh towel grips and a spare tube of nylon shuttles. Shared free for neighborhood evening games.', brand: 'Yonex', condition: 'GOOD', city: 'Pune', approxLocation: 'Shivajinagar, FC Road', exactPickupAddress: 'No. 14, Fergusson College Rd, Shivajinagar, Pune 411004', exactReturnAddress: 'No. 14, Fergusson College Rd, Shivajinagar, Pune 411004', latitude: 18.5236, longitude: 73.8414, sharingType: 'FREE', supportsHourly: true, supportsDaily: true, supportsWeekly: false, supportsMonthly: false, priceHourly: 0, priceDaily: 0, priceWeekly: 0, priceMonthly: 0, securityDeposit: 0, deliveryAvailable: false, deliveryCharge: 0, usageRules: 'Please return zipped inside racquet cover.', additionalInstructions: 'Evening pickups after 5:30 PM preferred.', imageKey: 'vector_sports', extraImages: [], status: 'ACTIVE', isAvailableNow: true, isFeatured: false, isTrending: false, viewCount: 49, moderationNote: '', createdAt: now - 6 * DAY_MS },
      { id: 12, ownerId: 5, categoryId: 11, subcategory: 'Folding Tables', itemName: 'Solid Oak 6-Ft Pop-Up Dining / Event Table', description: 'Minimal architectural folding table seating 6–8 guests. Matte oiled oak top with powder-coated charcoal steel folding legs. Fits in SUV boot.', brand: 'Urban Craft', condition: 'EXCELLENT', city: 'Pune', approxLocation: 'Wakad, Datta Mandir Rd', exactPickupAddress: 'Tower C-704, Blue Ridge, Hinjewadi Phase 1, Pune 411057', exactReturnAddress: 'Tower C-704, Blue Ridge, Hinjewadi Phase 1, Pune 411057', latitude: 18.5987, longitude: 73.7640, sharingType: 'PAID', supportsHourly: false, supportsDaily: true, supportsWeekly: true, supportsMonthly: false, priceHourly: 0, priceDaily: 480, priceWeekly: 2100, priceMonthly: 0, securityDeposit: 1500, deliveryAvailable: true, deliveryCharge: 250, usageRules: 'Use coasters for hot cookware. Indoor or covered patio only.', additionalInstructions: 'Two people recommended for unloading.', imageKey: 'vector_furniture', extraImages: [], status: 'ACTIVE', isAvailableNow: true, isFeatured: false, isTrending: false, viewCount: 53, moderationNote: '', createdAt: now - 4 * DAY_MS },
      { id: 13, ownerId: 5, categoryId: 12, subcategory: 'Kits', itemName: 'Precision Electronics Soldering Station', description: 'Short draft kit awaiting moderator approval before publishing.', brand: 'Hakko Clone', condition: 'FAIR', city: 'Pune', approxLocation: 'Hinjewadi', exactPickupAddress: 'Gate 2, Blue Ridge Township, Hinjewadi', exactReturnAddress: 'Gate 2, Blue Ridge Township, Hinjewadi', latitude: 18.5793, longitude: 73.7389, sharingType: 'PAID', supportsHourly: false, supportsDaily: true, supportsWeekly: false, supportsMonthly: false, priceHourly: 0, priceDaily: 150, priceWeekly: 0, priceMonthly: 0, securityDeposit: 4500, deliveryAvailable: false, deliveryCharge: 0, usageRules: 'Use only on heat-resistant mat.', additionalInstructions: 'Pending review queue sample.', imageKey: 'vector_espresso', extraImages: [], status: 'PENDING_REVIEW', isAvailableNow: false, isFeatured: false, isTrending: false, viewCount: 4, moderationNote: 'Queued for completeness check.', createdAt: now - 1 * DAY_MS },
    ],
    favorites: [],
    recentlyViewed: [],
    bookings: [
      { id: 1, bookingCode: 'SS-2026-1001', listingId: 1, ownerId: 1, borrowerId: 2, rentalUnit: 'DAILY', quantity: 2, startMillis: now - 18 * DAY_MS, endMillis: now - 16 * DAY_MS, agreedRentalPrice: 2300, securityDeposit: 4000, deliveryCharge: 0, totalAgreedAmount: 6300, isFreeSharing: false, deliveryMode: 'SELF_PICKUP', pickupLocation: 'Apt 302, Palm Grove, Lane 6, Koregaon Park', returnLocation: 'Apt 302, Palm Grove, Lane 6, Koregaon Park', borrowerLat: 18.5074, borrowerLng: 73.8077, specialConditions: 'Include spare battery.', status: 'COMPLETED', paymentStatus: 'PAID_MANUALLY_CONFIRMED', paymentNote: 'Settled directly via UPI; deposit refunded at return.', depositStatus: 'RETURNED', ownerConfirmedTerms: true, borrowerConfirmedTerms: true, ownerConfirmedPayment: true, borrowerMarkedPaid: true, razorpayOrderId: null, cancellationReason: '', agreementVersion: 1, createdAt: now - 20 * DAY_MS, updatedAt: now - 16 * DAY_MS },
      { id: 2, bookingCode: 'SS-2026-1002', listingId: 3, ownerId: 2, borrowerId: 3, rentalUnit: 'DAILY', quantity: 1, startMillis: now - 12 * DAY_MS, endMillis: now - 11 * DAY_MS, agreedRentalPrice: 340, securityDeposit: 1200, deliveryCharge: 100, totalAgreedAmount: 1640, isFreeSharing: false, deliveryMode: 'OWNER_DELIVERY', pickupLocation: 'House 214, High Street Lane, Baner', returnLocation: 'Studio B, Ideal Colony, Paud Road, Kothrud', borrowerLat: 18.5590, borrowerLng: 73.7868, specialConditions: 'Include 6mm masonry bit.', status: 'COMPLETED', paymentStatus: 'PAID_MANUALLY_CONFIRMED', paymentNote: 'Cash settled directly at handover.', depositStatus: 'RETURNED', ownerConfirmedTerms: true, borrowerConfirmedTerms: true, ownerConfirmedPayment: true, borrowerMarkedPaid: true, razorpayOrderId: null, cancellationReason: '', agreementVersion: 1, createdAt: now - 14 * DAY_MS, updatedAt: now - 11 * DAY_MS },
      { id: 3, bookingCode: 'SS-2026-1003', listingId: 7, ownerId: 2, borrowerId: 1, rentalUnit: 'WEEKLY', quantity: 1, startMillis: now - 10 * DAY_MS, endMillis: now - 3 * DAY_MS, agreedRentalPrice: 0, securityDeposit: 0, deliveryCharge: 0, totalAgreedAmount: 0, isFreeSharing: true, deliveryMode: 'SELF_PICKUP', pickupLocation: 'No. 48, Mayur Colony, Kothrud', returnLocation: 'No. 48, Mayur Colony, Kothrud', borrowerLat: 18.5362, borrowerLng: 73.8940, specialConditions: 'Free community share.', status: 'COMPLETED', paymentStatus: 'NOT_REQUIRED', paymentNote: 'Free sharing — no payment required.', depositStatus: 'NONE', ownerConfirmedTerms: true, borrowerConfirmedTerms: true, ownerConfirmedPayment: false, borrowerMarkedPaid: false, razorpayOrderId: null, cancellationReason: '', agreementVersion: 1, createdAt: now - 11 * DAY_MS, updatedAt: now - 3 * DAY_MS },
      { id: 4, bookingCode: 'SS-2026-1004', listingId: 5, ownerId: 3, borrowerId: 4, rentalUnit: 'WEEKLY', quantity: 1, startMillis: now - 2 * DAY_MS, endMillis: now + 5 * DAY_MS, agreedRentalPrice: 1200, securityDeposit: 1800, deliveryCharge: 0, totalAgreedAmount: 3000, isFreeSharing: false, deliveryMode: 'SELF_PICKUP', pickupLocation: 'House 214, High Street Lane, Baner', returnLocation: 'House 214, High Street Lane, Baner', borrowerLat: 18.5679, borrowerLng: 73.9143, specialConditions: 'Tuner & capo included.', status: 'ACTIVE_RENTAL', paymentStatus: 'PAYMENT_ARRANGED_DIRECTLY', paymentNote: 'UPI arranged directly at pickup (self-reported).', depositStatus: 'HELD_DIRECTLY', ownerConfirmedTerms: true, borrowerConfirmedTerms: true, ownerConfirmedPayment: true, borrowerMarkedPaid: true, razorpayOrderId: null, cancellationReason: '', agreementVersion: 1, createdAt: now - 3 * DAY_MS, updatedAt: now - 2 * DAY_MS },
      { id: 5, bookingCode: 'SS-2026-1005', listingId: 8, ownerId: 5, borrowerId: 1, rentalUnit: 'DAILY', quantity: 2, startMillis: now + 4 * DAY_MS, endMillis: now + 6 * DAY_MS, agreedRentalPrice: 1350, securityDeposit: 3000, deliveryCharge: 150, totalAgreedAmount: 4500, isFreeSharing: false, deliveryMode: 'OWNER_DELIVERY', pickupLocation: 'Hinjewadi Phase 1', returnLocation: 'Koregaon Park, Lane 6', borrowerLat: 18.5362, borrowerLng: 73.8940, specialConditions: 'Weekend terrace screening.', status: 'NEGOTIATING', paymentStatus: 'AWAITING_PAYMENT', paymentNote: 'Direct arrangement upon offer confirmation.', depositStatus: 'NONE', ownerConfirmedTerms: false, borrowerConfirmedTerms: true, ownerConfirmedPayment: false, borrowerMarkedPaid: false, razorpayOrderId: null, cancellationReason: '', agreementVersion: 2, createdAt: now - 1 * DAY_MS, updatedAt: now - 4 * HOUR_MS },
      { id: 6, bookingCode: 'SS-2026-1006', listingId: 6, ownerId: 4, borrowerId: 5, rentalUnit: 'DAILY', quantity: 2, startMillis: now - 8 * DAY_MS, endMillis: now - 6 * DAY_MS, agreedRentalPrice: 760, securityDeposit: 1500, deliveryCharge: 0, totalAgreedAmount: 2260, isFreeSharing: false, deliveryMode: 'SELF_PICKUP', pickupLocation: 'No. 19, Clover Park, Viman Nagar', returnLocation: 'No. 19, Clover Park, Viman Nagar', borrowerLat: 18.5793, borrowerLng: 73.7389, specialConditions: '2-day Rajmachi trek.', status: 'DISPUTED', paymentStatus: 'PAYMENT_DISPUTED', paymentNote: 'Deposit partial deduction under moderator review.', depositStatus: 'DISPUTED', ownerConfirmedTerms: true, borrowerConfirmedTerms: true, ownerConfirmedPayment: true, borrowerMarkedPaid: true, razorpayOrderId: null, cancellationReason: '', agreementVersion: 1, createdAt: now - 9 * DAY_MS, updatedAt: now - 5 * DAY_MS },
    ],
    offers: [
      { id: 1, bookingId: 5, proposerId: 1, proposerName: 'Ananya Rao', proposerSide: 'BORROWER', proposedUnit: 'DAILY', proposedQuantity: 2, proposedPrice: 1200, proposedDeliveryCharge: 150, proposedDeposit: 3000, startMillis: now + 4 * DAY_MS, endMillis: now + 6 * DAY_MS, deliveryMode: 'OWNER_DELIVERY', pickupLocation: 'Koregaon Park, Lane 6', returnLocation: 'Koregaon Park, Lane 6', note: 'Hosting a quiet Saturday documentary screening — would ₹1,200 for 2 days work?', status: 'COUNTERED', createdAt: now - 18 * HOUR_MS },
      { id: 2, bookingId: 5, proposerId: 5, proposerName: 'Divya Sharma', proposerSide: 'OWNER', proposedUnit: 'DAILY', proposedQuantity: 2, proposedPrice: 1350, proposedDeliveryCharge: 150, proposedDeposit: 3000, startMillis: now + 4 * DAY_MS, endMillis: now + 6 * DAY_MS, deliveryMode: 'OWNER_DELIVERY', pickupLocation: 'Koregaon Park, Lane 6', returnLocation: 'Koregaon Park, Lane 6', note: 'Happy to meet in the middle at ₹1,350 including HDMI cable and tripod mount.', status: 'PENDING', createdAt: now - 4 * HOUR_MS },
    ],
    handovers: [
      { id: 1, bookingId: 1, phase: 'PICKUP', powerAndFunctionOk: true, exteriorCleanOk: true, accessoriesCompleteOk: true, serialOrIdentityVerified: true, conditionNotes: 'Lens glass spotless, 2 charged batteries verified.', photos: ['Shutter check OK', 'Front element photo'], ownerConfirmed: true, borrowerConfirmed: true, ownerConfirmedAt: now - 18 * DAY_MS, borrowerConfirmedAt: now - 18 * DAY_MS },
      { id: 2, bookingId: 1, phase: 'RETURN', powerAndFunctionOk: true, exteriorCleanOk: true, accessoriesCompleteOk: true, serialOrIdentityVerified: true, conditionNotes: 'Returned clean in identical condition. Deposit returned.', photos: ['Return test frame'], ownerConfirmed: true, borrowerConfirmed: true, ownerConfirmedAt: now - 16 * DAY_MS, borrowerConfirmedAt: now - 16 * DAY_MS },
      { id: 3, bookingId: 4, phase: 'PICKUP', powerAndFunctionOk: true, exteriorCleanOk: true, accessoriesCompleteOk: true, serialOrIdentityVerified: true, conditionNotes: 'Fresh strings, capo and tuner checked.', photos: ['Headstock check'], ownerConfirmed: true, borrowerConfirmed: true, ownerConfirmedAt: now - 2 * DAY_MS, borrowerConfirmedAt: now - 2 * DAY_MS },
      { id: 4, bookingId: 6, phase: 'RETURN', powerAndFunctionOk: true, exteriorCleanOk: false, accessoriesCompleteOk: false, serialOrIdentityVerified: true, conditionNotes: '2 aluminum pegs missing; minor mud on rainfly skirt.', photos: ['Peg pouch count (10/12)'], ownerConfirmed: true, borrowerConfirmed: false, ownerConfirmedAt: now - 6 * DAY_MS, borrowerConfirmedAt: null },
    ],
    messages: [
      { id: 1, threadKey: 'booking_5', listingId: 8, bookingId: 5, senderId: 1, receiverId: 5, body: 'Hi Divya, does the projector include a standard HDMI cable?', isRead: true, createdAt: now - 19 * HOUR_MS },
      { id: 2, threadKey: 'booking_5', listingId: 8, bookingId: 5, senderId: 5, receiverId: 1, body: 'Yes, 2m HDMI cable and a compact table tripod are in the bag. I sent a counteroffer on the Negotiations tab.', isRead: false, createdAt: now - 4 * HOUR_MS },
    ],
    notifications: [],
    reviews: [
      { id: 1, bookingId: 1, listingId: 1, reviewerId: 2, revieweeId: 1, reviewerName: 'Rohan Kulkarni', rating: 5, comment: 'Spotless Canon 90D and super smooth pickup checklist in Koregaon Park. Would rent again.', isReported: false, createdAt: now - 15 * DAY_MS },
      { id: 2, bookingId: 1, listingId: 1, reviewerId: 1, revieweeId: 2, reviewerName: 'Ananya Rao', rating: 5, comment: 'Rohan returned the camera ahead of time with batteries charged.', isReported: false, createdAt: now - 15 * DAY_MS },
      { id: 3, bookingId: 2, listingId: 3, reviewerId: 3, revieweeId: 2, reviewerName: 'Meera Nair', rating: 5, comment: 'Bosch drill made mounting shelves effortless. Every bit was organized.', isReported: false, createdAt: now - 10 * DAY_MS },
      { id: 4, bookingId: 3, listingId: 7, reviewerId: 1, revieweeId: 2, reviewerName: 'Ananya Rao', rating: 5, comment: 'Generous free community share — loved reading the Swiss Grid hardcover.', isReported: false, createdAt: now - 3 * DAY_MS },
    ],
    disputes: [
      { id: 1, bookingId: 6, reporterId: 4, reportedUserId: 5, category: 'MISSING_ITEM', description: 'Two aluminum tent pegs were missing from the pouch on return and rainfly needed rinsing. Requesting ₹250 replacement check before returning full deposit.', evidence: ['Pickup pouch tag (12 pegs)', 'Return count photo (10 pegs)'], status: 'UNDER_REVIEW', resolutionDecision: '', resolvedByAdminId: null, createdAt: now - 5 * DAY_MS, resolvedAt: null },
    ],
    tickets: [
      { id: 1, ticketCode: 'SUP-2026-401', userId: 3, subject: 'How to log partial deposit return for cash rental', category: 'Payments & Deposits', description: 'Just confirming how to record a direct UPI rental settlement and cash refundable deposit note inside Booking Details.', relatedBookingId: 4, attachmentLabel: 'upi_note_screenshot.png', priority: 'LOW', status: 'OPEN', assignedAdminId: null, createdAt: now - 2 * DAY_MS, updatedAt: now - 2 * DAY_MS },
    ],
    supportMessages: [
      { id: 1, ticketId: 1, senderId: 3, senderName: 'Meera Nair', isStaff: false, isInternal: false, body: 'I checked the Payment Status modal and wanted to confirm it stays labelled as self-reported.', createdAt: now - 2 * DAY_MS },
    ],
    faqs: [
      { id: 1, category: 'Getting Started', question: 'What is SHARESPACE?', answer: 'SHARESPACE is a hyperlocal resource-sharing and rental marketplace starting in Pune. Borrow or lend everyday items free or for flexible hourly, daily, weekly, or monthly INR rates.', sortOrder: 1, isPublished: true },
      { id: 2, category: 'Getting Started', question: 'Do I need to pay online to sign up?', answer: 'No. Creating a Member account is free and SHARESPACE does not collect credit cards or charge online platform fees at launch.', sortOrder: 2, isPublished: true },
      { id: 3, category: 'Listing Items', question: 'Can I offer both Free Sharing and Paid Rentals?', answer: 'Yes. Each listing can be configured as Free Sharing or Paid Rental with independent INR prices for hourly, daily, weekly, and monthly durations.', sortOrder: 3, isPublished: true },
      { id: 4, category: 'Listing Items', question: 'Is my exact home address public?', answer: 'Never. Public listing pages show only an approximate ~600m neighborhood zone. Your exact pickup and return street addresses unlock strictly for booking participants after confirmation.', sortOrder: 4, isPublished: true },
      { id: 5, category: 'Borrowing & Renting', question: 'How are double bookings prevented?', answer: 'Once a booking reaches Confirmed or Active status, its date/hour window blocks overlapping requests automatically on the server before creation or offer acceptance.', sortOrder: 5, isPublished: true },
      { id: 6, category: 'Pricing & Negotiation', question: 'Does chatting confirm a price or booking?', answer: 'No. Chat is strictly for coordinating questions and logistics. Bookings only confirm when both owner and borrower accept the same structured offer version in the Negotiation room.', sortOrder: 6, isPublished: true },
      { id: 7, category: 'Pricing & Negotiation', question: 'Does the Smart Negotiation Helper send offers automatically?', answer: 'Never. The helper calculates variance and a suggested midpoint using real catalog pricing and only prefills your form if you click Use Draft.', sortOrder: 7, isPublished: true },
      { id: 8, category: 'Pickup & Return', question: 'How do dual-party handover checklists work?', answer: 'At both pickup and return, inspect working function, exterior condition, included accessories, and ID/serial together. Record notes and photo evidence, then both sides tap Confirm with timestamps.', sortOrder: 8, isPublished: true },
      { id: 9, category: 'Payments & Deposits', question: 'Why are payments labeled self-reported?', answer: 'Online card / Razorpay checkout is intentionally disabled at launch. Peers exchange agreed INR amounts directly via UPI or cash, and log status transparently as self-reported.', sortOrder: 9, isPublished: true },
      { id: 10, category: 'Cancellations', question: 'When can a booking be cancelled?', answer: 'Participants can cancel before pickup from Booking Details with a recorded reason. Late cancellations during active rental should be coordinated via chat or a support ticket.', sortOrder: 10, isPublished: true },
      { id: 11, category: 'Disputes & Damages', question: 'What happens if an item is damaged or missing parts?', answer: 'Open an evidence-based dispute from Booking Details. Administrators inspect locked terms, pickup/return checklists, and messages before deciding — no automatic penalties are applied.', sortOrder: 11, isPublished: true },
      { id: 12, category: 'Safety & Trust', question: 'Who can leave a rating and review?', answer: 'Only the owner and borrower of a booking that has reached Completed status can publish a transaction-linked review.', sortOrder: 12, isPublished: true },
      { id: 13, category: 'Account & Technical', question: 'How do I claim Super Admin access?', answer: 'On first run, tap Owner setup on the Sign In screen. Once the first Super Admin is created, bootstrap locks permanently so no one else can claim it.', sortOrder: 13, isPublished: true },
    ],
    reports: [
      { id: 1, targetType: 'LISTING', targetId: 13, reporterId: 2, reason: 'Security deposit looks unusually high compared to the ₹150 daily rate.', status: 'OPEN', adminNote: '', createdAt: now - 12 * HOUR_MS },
    ],
    settings: [
      { settingKey: 'platform_name', settingValue: 'SHARESPACE', label: 'Platform name', description: 'Brand title displayed across headers and receipts.', updatedBy: 'system' },
      { settingKey: 'tagline', settingValue: 'Access more. Own less.', label: 'Tagline', description: 'Primary editorial subtitle.', updatedBy: 'system' },
      { settingKey: 'launch_city', settingValue: 'Pune', label: 'Primary launch city', description: 'Default city for discovery and new listings.', updatedBy: 'system' },
      { settingKey: 'currency', settingValue: 'INR (₹)', label: 'Currency', description: 'All pricing and deposits are recorded in Indian Rupees.', updatedBy: 'system' },
      { settingKey: 'future_fee_pct', settingValue: '0', label: 'Service fee % (reserved)', description: 'Launch fee is 0%. Online payments are disabled.', updatedBy: 'system' },
      { settingKey: 'pre_moderation', settingValue: 'false', label: 'Require pre-moderation', description: 'If true, new listings start in Pending Review.', updatedBy: 'system' },
      { settingKey: 'announcement_banner', settingValue: 'Pune Launch · Zero online fees · Arrange INR payments directly with dual-party handover checklists', label: 'Announcement banner', description: 'Top subtle bar displayed on Home (leave blank to hide).', updatedBy: 'system' },
      { settingKey: 'cancellation_policy', settingValue: 'Free cancellation any time before pickup handover confirmation. Always log a reason.', label: 'Cancellation policy', description: 'Shown on booking detail and safety guide.', updatedBy: 'system' },
      { settingKey: 'community_guidelines', settingValue: 'Inspect items together at pickup and return, keep addresses private, and treat borrowed belongings like your own.', label: 'Community guidelines', description: 'Marketplace code of conduct.', updatedBy: 'system' },
    ],
    auditLogs: [
      { id: 1, adminId: 0, adminEmail: 'system', action: 'DATABASE_SEEDED', affectedResource: 'platform', resourceId: 'v1', previousValue: '', updatedValue: '12 categories, 13 listings, 13 FAQs initialized', createdAt: now - 1 * DAY_MS },
    ],
  };
}

function loadDb() {
  try {
    if (fs.existsSync(DATA_FILE)) {
      return JSON.parse(fs.readFileSync(DATA_FILE, 'utf8'));
    }
  } catch (err) {
    console.error('Failed to read DB file, reseeding:', err.message);
  }
  const seeded = buildSeedDb();
  saveDb(seeded);
  return seeded;
}

function saveDb(db) {
  try {
    fs.mkdirSync(DATA_DIR, { recursive: true });
    const tmp = `${DATA_FILE}.tmp`;
    fs.writeFileSync(tmp, JSON.stringify(db, null, 2), 'utf8');
    fs.renameSync(tmp, DATA_FILE);
  } catch (err) {
    if (err && (err.code === 'EROFS' || err.code === 'EACCES' || err.code === 'EPERM')) {
      DATA_DIR = path.join(os.tmpdir(), 'sharespace-data');
      DATA_FILE = path.join(DATA_DIR, 'sharespace.json');
      fs.mkdirSync(DATA_DIR, { recursive: true });
      const tmp = `${DATA_FILE}.tmp`;
      fs.writeFileSync(tmp, JSON.stringify(db, null, 2), 'utf8');
      fs.renameSync(tmp, DATA_FILE);
      return;
    }
    throw err;
  }
}

let db = loadDb();

function nextId(table) {
  db.seq[table] = (db.seq[table] || 1) + 1;
  return db.seq[table] - 1;
}

function appendAudit(admin, action, affectedResource, resourceId, previousValue = '', updatedValue = '') {
  db.auditLogs.unshift({
    id: nextId('auditLogs'),
    adminId: admin.id,
    adminEmail: admin.email,
    action,
    affectedResource,
    resourceId: String(resourceId),
    previousValue: String(previousValue),
    updatedValue: String(updatedValue),
    createdAt: Date.now(),
  });
}

function notify(userId, type, title, body, targetRoute = 'BOOKINGS', targetId = null) {
  db.notifications.unshift({
    id: nextId('notifications'),
    userId,
    type,
    title,
    body,
    targetRoute,
    targetId,
    isRead: false,
    createdAt: Date.now(),
  });
}

function hasOverlap(listingId, startMillis, endMillis, excludeBookingId = -1) {
  return db.bookings.some(
    (b) =>
      b.listingId === listingId &&
      b.id !== excludeBookingId &&
      BLOCKING_STATUSES.has(b.status) &&
      startMillis < b.endMillis &&
      endMillis > b.startMillis
  );
}

function isSuperAdminClaimed() {
  return db.users.some((u) => u.role === 'SUPER_ADMIN' && u.passwordHash !== LOCKED_HASH);
}

// ── Sanitized Views (never expose passwordHash, resetCode, hidden exact addresses, or private notes) ─

function sanitizeUser(u, viewer) {
  const isSelf = viewer && viewer.id === u.id;
  const isAdmin = viewer && (viewer.role === 'ADMIN' || viewer.role === 'SUPER_ADMIN');
  return {
    id: u.id,
    name: u.name,
    email: isSelf || isAdmin ? u.email : undefined,
    phone: isSelf || isAdmin ? u.phone : undefined,
    city: u.city,
    approxLocation: u.approxLocation,
    bio: u.bio,
    role: u.role,
    emailVerified: u.emailVerified,
    identityVerificationStatus: u.identityVerificationStatus,
    isSuspended: u.isSuspended,
    suspensionReason: isSelf || isAdmin ? u.suspensionReason : '',
    rating: u.rating,
    reviewCount: u.reviewCount,
    completedRentals: u.completedRentals,
    avatarInitials: u.avatarInitials || initialsOf(u.name),
    memberSince: u.memberSince,
  };
}

function sanitizeListing(l, viewer) {
  const isOwner = viewer && viewer.id === l.ownerId;
  const isAdmin = viewer && (viewer.role === 'ADMIN' || viewer.role === 'SUPER_ADMIN');
  return {
    ...l,
    exactPickupAddress: isOwner || isAdmin ? l.exactPickupAddress : null,
    exactReturnAddress: isOwner || isAdmin ? l.exactReturnAddress : null,
  };
}

function sanitizeBooking(b, viewer) {
  const isParticipant = viewer && (viewer.id === b.ownerId || viewer.id === b.borrowerId);
  const isAdmin = viewer && (viewer.role === 'ADMIN' || viewer.role === 'SUPER_ADMIN');
  const reveal = (isParticipant || isAdmin) && REVEAL_STATUSES.has(b.status);
  const listing = db.listings.find((l) => l.id === b.listingId);
  return {
    ...b,
    pickupLocation: reveal ? b.pickupLocation : (listing?.approxLocation || 'Neighborhood zone'),
    returnLocation: reveal ? b.returnLocation : (listing?.approxLocation || 'Neighborhood zone'),
    exactUnlocked: reveal,
  };
}

function buildStatePayload(viewer) {
  const isAdmin = viewer && (viewer.role === 'ADMIN' || viewer.role === 'SUPER_ADMIN');
  const visibleBookings = viewer
    ? (isAdmin ? db.bookings : db.bookings.filter((b) => b.ownerId === viewer.id || b.borrowerId === viewer.id))
    : [];
  const visibleBookingIds = new Set(visibleBookings.map((b) => b.id));
  const visibleTickets = viewer
    ? (isAdmin ? db.tickets : db.tickets.filter((t) => t.userId === viewer.id))
    : [];
  const visibleTicketIds = new Set(visibleTickets.map((t) => t.id));

  return {
    currentUser: viewer ? sanitizeUser(viewer, viewer) : null,
    superAdminClaimed: isSuperAdminClaimed(),
    users: db.users.map((u) => sanitizeUser(u, viewer)),
    categories: db.categories,
    listings: db.listings
      .filter((l) => isAdmin || (viewer && l.ownerId === viewer.id) || l.status === 'ACTIVE')
      .map((l) => sanitizeListing(l, viewer)),
    favoriteIds: viewer ? db.favorites.filter((f) => f.userId === viewer.id).map((f) => f.listingId) : [],
    recentlyViewedIds: viewer
      ? db.recentlyViewed.filter((r) => r.userId === viewer.id).sort((a, b) => b.viewedAt - a.viewedAt).slice(0, 8).map((r) => r.listingId)
      : [],
    bookings: visibleBookings.map((b) => sanitizeBooking(b, viewer)),
    offers: db.offers.filter((o) => visibleBookingIds.has(o.bookingId)),
    handovers: db.handovers.filter((h) => visibleBookingIds.has(h.bookingId)),
    messages: viewer
      ? (isAdmin ? db.messages : db.messages.filter((m) => m.senderId === viewer.id || m.receiverId === viewer.id))
      : [],
    notifications: viewer ? db.notifications.filter((n) => n.userId === viewer.id) : [],
    reviews: db.reviews,
    disputes: db.disputes.filter((d) => visibleBookingIds.has(d.bookingId)),
    tickets: visibleTickets,
    supportMessages: db.supportMessages.filter(
      (sm) => visibleTicketIds.has(sm.ticketId) && (!sm.isInternal || isAdmin)
    ),
    faqs: isAdmin ? db.faqs : db.faqs.filter((f) => f.isPublished),
    reports: isAdmin ? db.reports : [],
    settings: db.settings,
    auditLogs: isAdmin ? db.auditLogs : [],
    publicStats: {
      activeListings: db.listings.filter((l) => l.status === 'ACTIVE').length,
      freeListings: db.listings.filter((l) => l.status === 'ACTIVE' && l.sharingType === 'FREE').length,
      completedRentals: db.bookings.filter((b) => b.status === 'COMPLETED').length,
      membersCount: db.users.filter((u) => !u.isSuspended).length,
      categoriesCount: db.categories.filter((c) => c.isActive).length,
    },
    apkAvailable: fs.existsSync(APK_PATH),
    designatedOwnerEmail: isSuperAdminClaimed() ? null : DESIGNATED_OWNER_EMAIL,
  };
}

// ── HTTP Utilities ──────────────────────────────────────────────────────────────────────────────

function sendJson(res, status, data, extraHeaders = {}) {
  const body = JSON.stringify(data);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store',
    ...extraHeaders,
  });
  res.end(body);
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on('data', (c) => {
      size += c.length;
      if (size > 6 * 1024 * 1024) {
        reject(new Error('Payload too large'));
        req.destroy();
        return;
      }
      chunks.push(c);
    });
    req.on('end', () => {
      try {
        const raw = Buffer.concat(chunks).toString('utf8');
        resolve(raw ? JSON.parse(raw) : {});
      } catch {
        reject(new Error('Invalid JSON payload'));
      }
    });
    req.on('error', reject);
  });
}

function sessionCookie(token) {
  return `ss_session=${token}; Path=/; HttpOnly; SameSite=None; Secure; Partitioned; Max-Age=604800`;
}

function clearCookie() {
  return 'ss_session=; Path=/; HttpOnly; SameSite=None; Secure; Partitioned; Max-Age=0';
}

function isCsrfSafe(req) {
  if (req.headers.authorization && req.headers.authorization.startsWith('Bearer ')) return true;
  if (!req.headers.cookie || !req.headers.cookie.includes('ss_session=')) return true;
  if (req.headers['x-requested-with']) return true;
  const origin = req.headers.origin;
  const expectedHost = (req.headers['x-forwarded-host'] || req.headers.host || '').split(',')[0].trim();
  if (origin && expectedHost) {
    try { return new URL(origin).host === expectedHost; } catch { return false; }
  }
  return false;
}

function requireAuth(req, res) {
  const s = getSessionUser(req, db);
  if (!s) {
    sendJson(res, 401, { error: 'Sign in required.' });
    return null;
  }
  return s;
}

function requireAdmin(req, res) {
  const s = requireAuth(req, res);
  if (!s) return null;
  if (s.user.role !== 'ADMIN' && s.user.role !== 'SUPER_ADMIN') {
    sendJson(res, 403, { error: 'Administrator access required.' });
    return null;
  }
  return s;
}

function requireSuperAdmin(req, res) {
  const s = requireAuth(req, res);
  if (!s) return null;
  if (s.user.role !== 'SUPER_ADMIN') {
    sendJson(res, 403, { error: 'Super Admin access required.' });
    return null;
  }
  return s;
}

function recalcRating(userId) {
  const revs = db.reviews.filter((r) => r.revieweeId === userId);
  const u = db.users.find((x) => x.id === userId);
  if (!u) return;
  u.reviewCount = revs.length;
  u.rating = revs.length ? Math.round((revs.reduce((s, r) => s + r.rating, 0) / revs.length) * 10) / 10 : 0;
}

function csvEscape(v) {
  const s = String(v ?? '');
  return /[",\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
}

// ── Main HTTP Server ────────────────────────────────────────────────────────────────────────────

const server = http.createServer(async (req, res) => {
  try {
    const url = new URL(req.url || '/', `http://localhost:${PORT}`);
    const pathname = url.pathname;
    const method = req.method || 'GET';

    // CSRF protection for cookie-authenticated state-changing API requests
    if (pathname.startsWith('/api/') && !['GET', 'HEAD', 'OPTIONS'].includes(method) && !isCsrfSafe(req)) {
      return sendJson(res, 403, { error: 'Cross-site request blocked.' });
    }

    // Serve generated studio product images safely via allowlist
    if ((method === 'GET' || method === 'HEAD') && pathname.startsWith('/media/')) {
      const key = pathname.slice('/media/'.length).replace(/\.jpg$/, '');
      const filename = MEDIA_MAP[key];
      if (!filename) { res.writeHead(404); res.end('Not found'); return; }
      const base = path.basename(filename);
      const candidates = [
        ...MEDIA_DIRS.map((dir) => path.join(dir, base)),
        path.join(__dirname, 'dist', 'media', `${key}.jpg`),
      ];
      const filePath = candidates.find((p) => fs.existsSync(p));
      if (!filePath) { res.writeHead(404); res.end('Not found'); return; }
      const stat = fs.statSync(filePath);
      res.writeHead(200, {
        'Content-Type': 'image/jpeg',
        'Content-Length': stat.size,
        'Cache-Control': 'public, max-age=86400',
      });
      if (method === 'HEAD') { res.end(); return; }
      fs.createReadStream(filePath).pipe(res);
      return;
    }

    // Serve favicon.ico if present
    if ((method === 'GET' || method === 'HEAD') && pathname === '/favicon.ico') {
      const ico = [path.join(__dirname, 'public', 'favicon.ico'), path.join(__dirname, 'favicon.ico')].find((p) => fs.existsSync(p));
      if (ico) {
        const stat = fs.statSync(ico);
        res.writeHead(200, { 'Content-Type': 'image/x-icon', 'Content-Length': stat.size, 'Cache-Control': 'public, max-age=86400' });
        if (method === 'HEAD') { res.end(); return; }
        fs.createReadStream(ico).pipe(res);
        return;
      }
    }

    // Serve compiled Android APK download
    if ((method === 'GET' || method === 'HEAD') && pathname === '/download/sharespace-debug.apk') {
      if (!fs.existsSync(APK_PATH)) { res.writeHead(404); res.end('APK not built yet'); return; }
      const stat = fs.statSync(APK_PATH);
      res.writeHead(200, {
        'Content-Type': 'application/vnd.android.package-archive',
        'Content-Disposition': 'attachment; filename="sharespace-debug.apk"',
        'Content-Length': stat.size,
      });
      if (method === 'HEAD') { res.end(); return; }
      fs.createReadStream(APK_PATH).pipe(res);
      return;
    }

    // Health endpoint
    if (method === 'GET' && pathname === '/api/health') {
      return sendJson(res, 200, { ok: true, app: 'SHARESPACE' });
    }

    // Full hydrated state (scoped strictly by verified session)
    if (method === 'GET' && pathname === '/api/state') {
      const s = getSessionUser(req, db);
      return sendJson(res, 200, buildStatePayload(s?.user || null));
    }

    // ── Auth Routes ────────────────────────────────────────────────────────────
    if (method === 'POST' && pathname === '/api/auth/claim-super-admin') {
      if (isSuperAdminClaimed()) return sendJson(res, 409, { error: 'Super Admin bootstrap is already permanently locked.' });
      const b = await readBody(req);
      const name = String(b.name || '').trim();
      const email = String(b.email || '').trim().toLowerCase();
      const pw = String(b.password || '');
      const city = String(b.city || 'Pune').trim() || 'Pune';
      if (name.length < 2) return sendJson(res, 400, { error: 'Enter your full name.' });
      if (!validateEmail(email)) return sendJson(res, 400, { error: 'Enter a valid email address.' });
      if (email !== DESIGNATED_OWNER_EMAIL) {
        return sendJson(res, 403, { error: `Super Admin ownership is restricted to ${DESIGNATED_OWNER_EMAIL}.` });
      }
      const pwErr = validatePassword(pw);
      if (pwErr) return sendJson(res, 400, { error: pwErr });
      if (db.users.some((u) => u.email.toLowerCase() === email)) {
        return sendJson(res, 409, { error: 'An account with this email already exists.' });
      }
      const user = {
        id: nextId('users'),
        name, email, passwordHash: hashPassword(pw),
        phone: '', city, approxLocation: 'Koregaon Park', bio: 'Platform owner & Super Admin.',
        role: 'SUPER_ADMIN', emailVerified: true, identityVerificationStatus: 'UNVERIFIED',
        isSuspended: false, suspensionReason: '', rating: 0, reviewCount: 0, completedRentals: 0,
        avatarInitials: initialsOf(name), resetCode: null, memberSince: Date.now(),
      };
      db.users.push(user);
      appendAudit(user, 'SUPER_ADMIN_CLAIMED', 'profile', user.id, 'unclaimed', email);
      saveDb(db);
      const token = createSession(user.id);
      return sendJson(res, 201, { token, state: buildStatePayload(user) }, { 'Set-Cookie': sessionCookie(token) });
    }

    if (method === 'POST' && pathname === '/api/auth/register') {
      const b = await readBody(req);
      const name = String(b.name || '').trim();
      const email = String(b.email || '').trim().toLowerCase();
      const pw = String(b.password || '');
      if (name.length < 2) return sendJson(res, 400, { error: 'Enter your full name.' });
      if (!validateEmail(email)) return sendJson(res, 400, { error: 'Enter a valid email address.' });
      const pwErr = validatePassword(pw);
      if (pwErr) return sendJson(res, 400, { error: pwErr });
      if (!isSuperAdminClaimed() && email === DESIGNATED_OWNER_EMAIL) {
        return sendJson(res, 409, { error: 'This email is reserved for the platform owner. Use Owner setup to initialize Super Admin.' });
      }
      if (db.users.some((u) => u.email.toLowerCase() === email)) {
        return sendJson(res, 409, { error: 'An account with this email already exists.' });
      }
      // Strictly enforce Member role on public signup
      const user = {
        id: nextId('users'),
        name, email, passwordHash: hashPassword(pw),
        phone: String(b.phone || '').trim(),
        city: String(b.city || 'Pune').trim() || 'Pune',
        approxLocation: String(b.area || 'Koregaon Park').trim() || 'Koregaon Park',
        bio: '', role: 'USER', emailVerified: false, identityVerificationStatus: 'UNVERIFIED',
        isSuspended: false, suspensionReason: '', rating: 0, reviewCount: 0, completedRentals: 0,
        avatarInitials: initialsOf(name), resetCode: null, memberSince: Date.now(),
      };
      db.users.push(user);
      saveDb(db);
      const token = createSession(user.id);
      return sendJson(res, 201, { token, state: buildStatePayload(user) }, { 'Set-Cookie': sessionCookie(token) });
    }

    if (method === 'POST' && pathname === '/api/auth/login') {
      const b = await readBody(req);
      const email = String(b.email || '').trim().toLowerCase();
      const pw = String(b.password || '');
      const user = db.users.find((u) => u.email.toLowerCase() === email);
      if (!user || !verifyPassword(pw, user.passwordHash)) {
        return sendJson(res, 401, { error: 'Invalid email or password.' });
      }
      if (user.isSuspended) {
        return sendJson(res, 403, { error: `Account suspended: ${user.suspensionReason || 'Contact support.'}` });
      }
      const token = createSession(user.id);
      return sendJson(res, 200, { token, state: buildStatePayload(user) }, { 'Set-Cookie': sessionCookie(token) });
    }

    if (method === 'POST' && pathname === '/api/auth/logout') {
      const s = getSessionUser(req, db);
      if (s) sessions.delete(s.token);
      return sendJson(res, 200, { state: buildStatePayload(null) }, { 'Set-Cookie': clearCookie() });
    }

    if (method === 'POST' && pathname === '/api/auth/request-reset') {
      const b = await readBody(req);
      const email = String(b.email || '').trim().toLowerCase();
      const user = db.users.find((u) => u.email.toLowerCase() === email && u.passwordHash !== LOCKED_HASH);
      if (!user) return sendJson(res, 404, { error: 'No active login account found for that email.' });
      const code = crypto.randomBytes(3).toString('hex').toUpperCase();
      user.resetCode = code;
      saveDb(db);
      return sendJson(res, 200, { code });
    }

    if (method === 'POST' && pathname === '/api/auth/complete-reset') {
      const b = await readBody(req);
      const email = String(b.email || '').trim().toLowerCase();
      const code = String(b.code || '').trim().toUpperCase();
      const pw = String(b.newPassword || '');
      const pwErr = validatePassword(pw);
      if (pwErr) return sendJson(res, 400, { error: pwErr });
      const user = db.users.find((u) => u.email.toLowerCase() === email && u.passwordHash !== LOCKED_HASH);
      if (!user || !user.resetCode || user.resetCode !== code) {
        return sendJson(res, 400, { error: 'Invalid or expired reset code.' });
      }
      user.passwordHash = hashPassword(pw);
      user.resetCode = null;
      saveDb(db);
      return sendJson(res, 200, { ok: true });
    }

    if (method === 'POST' && pathname === '/api/profile/update') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const name = String(b.name || '').trim();
      if (name.length < 2) return sendJson(res, 400, { error: 'Name is required.' });
      s.user.name = name;
      s.user.avatarInitials = initialsOf(name);
      s.user.phone = String(b.phone || '').trim();
      s.user.city = String(b.city || 'Pune').trim() || 'Pune';
      s.user.approxLocation = String(b.area || s.user.approxLocation).trim();
      s.user.bio = String(b.bio || '').trim().slice(0, 400);
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/profile/verify-email') {
      const s = requireAuth(req, res); if (!s) return;
      s.user.emailVerified = true;
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/profile/change-password') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      if (!verifyPassword(String(b.current || ''), s.user.passwordHash)) {
        return sendJson(res, 400, { error: 'Current password is incorrect.' });
      }
      const pwErr = validatePassword(String(b.next || ''));
      if (pwErr) return sendJson(res, 400, { error: pwErr });
      s.user.passwordHash = hashPassword(String(b.next));
      saveDb(db);
      return sendJson(res, 200, { ok: true });
    }

    // ── Listings & Favorites ───────────────────────────────────────────────────
    if (method === 'POST' && pathname === '/api/listings/view') {
      const b = await readBody(req);
      const l = db.listings.find((x) => x.id === Number(b.listingId));
      if (l) {
        l.viewCount += 1;
        const s = getSessionUser(req, db);
        if (s) {
          db.recentlyViewed = db.recentlyViewed.filter((r) => !(r.userId === s.user.id && r.listingId === l.id));
          db.recentlyViewed.unshift({ userId: s.user.id, listingId: l.id, viewedAt: Date.now() });
        }
        saveDb(db);
      }
      return sendJson(res, 200, { ok: true });
    }

    if (method === 'POST' && pathname === '/api/favorites/toggle') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const lid = Number(b.listingId);
      const exists = db.favorites.some((f) => f.userId === s.user.id && f.listingId === lid);
      if (exists) db.favorites = db.favorites.filter((f) => !(f.userId === s.user.id && f.listingId === lid));
      else db.favorites.push({ userId: s.user.id, listingId: lid, createdAt: Date.now() });
      saveDb(db);
      return sendJson(res, 200, { added: !exists, state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/listings/save') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const itemName = String(b.itemName || '').trim();
      const description = String(b.description || '').trim();
      const approxLocation = String(b.approxLocation || '').trim();
      if (itemName.length < 3 || description.length < 10 || approxLocation.length < 2) {
        return sendJson(res, 400, { error: 'Enter an item name (3+ chars), description (10+ chars), and area.' });
      }
      const isFree = b.sharingType === 'FREE';
      const supportsHourly = Boolean(b.supportsHourly);
      const supportsDaily = Boolean(b.supportsDaily);
      const supportsWeekly = Boolean(b.supportsWeekly);
      const supportsMonthly = Boolean(b.supportsMonthly);
      if (!supportsHourly && !supportsDaily && !supportsWeekly && !supportsMonthly) {
        return sendJson(res, 400, { error: 'Select at least one rental duration.' });
      }
      const preMod = db.settings.find((x) => x.settingKey === 'pre_moderation')?.settingValue === 'true';
      const imgKey = String(b.imageKey || 'photo_dslr');
      const isSafeDataImage = /^data:image\/(png|jpeg|jpg|webp|gif);base64,[A-Za-z0-9+/=]+$/.test(imgKey) && imgKey.length <= 2_500_000;
      const safeImageKey = (MEDIA_MAP[imgKey] || /^vector_[a-z0-9_]+$/.test(imgKey) || isSafeDataImage)
        ? imgKey : 'photo_dslr';

      if (b.id && Number(b.id) > 0) {
        const existing = db.listings.find((x) => x.id === Number(b.id));
        if (!existing) return sendJson(res, 404, { error: 'Listing not found.' });
        if (existing.ownerId !== s.user.id && s.user.role === 'USER') {
          return sendJson(res, 403, { error: 'Not allowed to edit this listing.' });
        }
        Object.assign(existing, {
          categoryId: Number(b.categoryId) || existing.categoryId,
          subcategory: String(b.subcategory || existing.subcategory).trim(),
          itemName, description,
          brand: String(b.brand || '').trim(),
          condition: String(b.condition || 'EXCELLENT'),
          city: String(b.city || 'Pune').trim(),
          approxLocation,
          exactPickupAddress: String(b.exactPickupAddress || approxLocation).trim(),
          exactReturnAddress: String(b.exactReturnAddress || b.exactPickupAddress || approxLocation).trim(),
          sharingType: isFree ? 'FREE' : 'PAID',
          supportsHourly, supportsDaily, supportsWeekly, supportsMonthly,
          priceHourly: isFree ? 0 : Math.max(0, Number(b.priceHourly) || 0),
          priceDaily: isFree ? 0 : Math.max(0, Number(b.priceDaily) || 0),
          priceWeekly: isFree ? 0 : Math.max(0, Number(b.priceWeekly) || 0),
          priceMonthly: isFree ? 0 : Math.max(0, Number(b.priceMonthly) || 0),
          securityDeposit: Math.max(0, Number(b.securityDeposit) || 0),
          deliveryAvailable: Boolean(b.deliveryAvailable),
          deliveryCharge: b.deliveryAvailable ? Math.max(0, Number(b.deliveryCharge) || 0) : 0,
          usageRules: String(b.usageRules || '').trim(),
          additionalInstructions: String(b.additionalInstructions || '').trim(),
          imageKey: safeImageKey,
          isAvailableNow: b.isAvailableNow !== false,
        });
        saveDb(db);
        return sendJson(res, 200, { id: existing.id, state: buildStatePayload(s.user) });
      }

      const created = {
        id: nextId('listings'),
        ownerId: s.user.id,
        categoryId: Number(b.categoryId) || 1,
        subcategory: String(b.subcategory || 'General').trim(),
        itemName, description,
        brand: String(b.brand || '').trim(),
        condition: String(b.condition || 'EXCELLENT'),
        city: String(b.city || 'Pune').trim(),
        approxLocation,
        exactPickupAddress: String(b.exactPickupAddress || approxLocation).trim(),
        exactReturnAddress: String(b.exactReturnAddress || b.exactPickupAddress || approxLocation).trim(),
        latitude: 18.5204 + (Math.random() - 0.5) * 0.05,
        longitude: 73.8567 + (Math.random() - 0.5) * 0.05,
        sharingType: isFree ? 'FREE' : 'PAID',
        supportsHourly, supportsDaily, supportsWeekly, supportsMonthly,
        priceHourly: isFree ? 0 : Math.max(0, Number(b.priceHourly) || 0),
        priceDaily: isFree ? 0 : Math.max(0, Number(b.priceDaily) || 0),
        priceWeekly: isFree ? 0 : Math.max(0, Number(b.priceWeekly) || 0),
        priceMonthly: isFree ? 0 : Math.max(0, Number(b.priceMonthly) || 0),
        securityDeposit: Math.max(0, Number(b.securityDeposit) || 0),
        deliveryAvailable: Boolean(b.deliveryAvailable),
        deliveryCharge: b.deliveryAvailable ? Math.max(0, Number(b.deliveryCharge) || 0) : 0,
        usageRules: String(b.usageRules || '').trim(),
        additionalInstructions: String(b.additionalInstructions || '').trim(),
        imageKey: safeImageKey,
        extraImages: [],
        status: preMod ? 'PENDING_REVIEW' : 'ACTIVE',
        isAvailableNow: b.isAvailableNow !== false,
        isFeatured: false, isTrending: false, viewCount: 0, moderationNote: '',
        createdAt: Date.now(),
      };
      db.listings.unshift(created);
      saveDb(db);
      return sendJson(res, 201, { id: created.id, state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/listings/owner-status') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const l = db.listings.find((x) => x.id === Number(b.listingId));
      if (!l) return sendJson(res, 404, { error: 'Listing not found.' });
      if (l.ownerId !== s.user.id) return sendJson(res, 403, { error: 'Only the owner can update this listing.' });
      if (!['ACTIVE', 'PAUSED', 'DELETED'].includes(b.status)) return sendJson(res, 400, { error: 'Invalid status.' });
      l.status = b.status;
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    // ── Bookings, Conflict Check, Smart Offers & Handover ──────────────────────
    if (method === 'GET' && pathname === '/api/bookings/conflict') {
      const lid = Number(url.searchParams.get('listingId'));
      const start = Number(url.searchParams.get('startMillis'));
      const end = Number(url.searchParams.get('endMillis'));
      return sendJson(res, 200, { conflict: hasOverlap(lid, start, end) });
    }

    if (method === 'POST' && pathname === '/api/bookings/request') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const l = db.listings.find((x) => x.id === Number(b.listingId) && x.status === 'ACTIVE');
      if (!l) return sendJson(res, 404, { error: 'Listing unavailable.' });
      if (l.ownerId === s.user.id) return sendJson(res, 400, { error: 'You cannot book your own listing.' });
      const unit = UNIT_MS[b.unit] ? b.unit : 'DAILY';
      const qty = Math.max(1, Math.min(60, Number(b.quantity) || 1));
      const startMillis = Number(b.startMillis) || (Date.now() + DAY_MS);
      const endMillis = startMillis + qty * UNIT_MS[unit];
      if (hasOverlap(l.id, startMillis, endMillis)) {
        return sendJson(res, 409, { error: 'Selected dates overlap an already confirmed or active booking.' });
      }
      const isFree = l.sharingType === 'FREE';
      const unitRate = unit === 'HOURLY' ? l.priceHourly : unit === 'WEEKLY' ? l.priceWeekly : unit === 'MONTHLY' ? l.priceMonthly : l.priceDaily;
      const basePrice = isFree ? 0 : unitRate * qty;
      const proposed = isFree ? 0 : (b.proposedPrice != null && b.proposedPrice !== '' ? Math.max(0, Number(b.proposedPrice)) : basePrice);
      const isNegotiating = !isFree && proposed !== basePrice;
      const deliveryMode = String(b.deliveryMode || 'SELF_PICKUP');
      const deliveryCharge = deliveryMode === 'OWNER_DELIVERY' && l.deliveryAvailable ? l.deliveryCharge : 0;
      const id = nextId('bookings');
      const code = `SS-2026-${1000 + id}`;
      const booking = {
        id, bookingCode: code, listingId: l.id, ownerId: l.ownerId, borrowerId: s.user.id,
        rentalUnit: unit, quantity: qty, startMillis, endMillis,
        agreedRentalPrice: proposed, securityDeposit: l.securityDeposit, deliveryCharge,
        totalAgreedAmount: proposed + deliveryCharge + l.securityDeposit,
        isFreeSharing: isFree, deliveryMode,
        pickupLocation: String(b.pickupLocation || l.exactPickupAddress || l.approxLocation).trim(),
        returnLocation: String(b.returnLocation || l.exactReturnAddress || l.approxLocation).trim(),
        borrowerLat: 18.5204, borrowerLng: 73.8567,
        specialConditions: String(b.specialRequirements || '').trim(),
        status: isNegotiating ? 'NEGOTIATING' : 'AWAITING_OWNER_RESPONSE',
        paymentStatus: isFree && l.securityDeposit === 0 ? 'NOT_REQUIRED' : 'AWAITING_PAYMENT',
        paymentNote: 'Direct arrangement between owner and borrower (no online payment collected).',
        depositStatus: 'NONE', ownerConfirmedTerms: false, borrowerConfirmedTerms: true,
        ownerConfirmedPayment: false, borrowerMarkedPaid: false, razorpayOrderId: null,
        cancellationReason: '', agreementVersion: 1, createdAt: Date.now(), updatedAt: Date.now(),
      };
      db.bookings.unshift(booking);
      db.offers.push({
        id: nextId('offers'),
        bookingId: id, proposerId: s.user.id, proposerName: s.user.name, proposerSide: 'BORROWER',
        proposedUnit: unit, proposedQuantity: qty, proposedPrice: proposed,
        proposedDeliveryCharge: deliveryCharge, proposedDeposit: l.securityDeposit,
        startMillis, endMillis, deliveryMode,
        pickupLocation: booking.pickupLocation, returnLocation: booking.returnLocation,
        note: booking.specialConditions || (isNegotiating ? 'Proposed custom rental rate.' : 'Requested at listed pricing.'),
        status: 'PENDING', createdAt: Date.now(),
      });
      notify(l.ownerId, 'RENTAL_REQUEST', `New request for ${l.itemName}`, `${s.user.name} sent ${code}.`, 'BOOKING_DETAIL', id);
      saveDb(db);
      return sendJson(res, 201, { id, state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/offers/counter') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const bk = db.bookings.find((x) => x.id === Number(b.bookingId));
      if (!bk) return sendJson(res, 404, { error: 'Booking not found.' });
      if (bk.ownerId !== s.user.id && bk.borrowerId !== s.user.id) return sendJson(res, 403, { error: 'Not a booking participant.' });
      const unit = UNIT_MS[b.unit] ? b.unit : bk.rentalUnit;
      const qty = Math.max(1, Math.min(60, Number(b.quantity) || bk.quantity));
      const startMillis = Number(b.startMillis) || bk.startMillis;
      const endMillis = startMillis + qty * UNIT_MS[unit];
      if (hasOverlap(bk.listingId, startMillis, endMillis, bk.id)) {
        return sendJson(res, 409, { error: 'Proposed dates conflict with another confirmed booking.' });
      }
      db.offers.filter((o) => o.bookingId === bk.id && o.status === 'PENDING').forEach((o) => { o.status = 'COUNTERED'; });
      const price = bk.isFreeSharing ? 0 : Math.max(0, Number(b.price) || 0);
      const del = Math.max(0, Number(b.deliveryCharge) || 0);
      const isOwner = bk.ownerId === s.user.id;
      db.offers.push({
        id: nextId('offers'),
        bookingId: bk.id, proposerId: s.user.id, proposerName: s.user.name,
        proposerSide: isOwner ? 'OWNER' : 'BORROWER',
        proposedUnit: unit, proposedQuantity: qty, proposedPrice: price,
        proposedDeliveryCharge: del, proposedDeposit: bk.securityDeposit,
        startMillis, endMillis, deliveryMode: String(b.deliveryMode || bk.deliveryMode),
        pickupLocation: String(b.pickupLocation || bk.pickupLocation).trim(),
        returnLocation: String(b.returnLocation || bk.returnLocation).trim(),
        note: String(b.note || '').trim(),
        status: 'PENDING', createdAt: Date.now(),
      });
      bk.status = 'NEGOTIATING';
      bk.agreementVersion += 1;
      bk.updatedAt = Date.now();
      notify(isOwner ? bk.borrowerId : bk.ownerId, 'COUNTEROFFER', `Counteroffer on ${bk.bookingCode}`, `${s.user.name} proposed updated terms.`, 'NEGOTIATION', bk.id);
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/offers/accept') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const offer = db.offers.find((o) => o.id === Number(b.offerId));
      if (!offer || offer.status !== 'PENDING') return sendJson(res, 400, { error: 'Offer is no longer pending.' });
      const bk = db.bookings.find((x) => x.id === offer.bookingId);
      if (!bk || (bk.ownerId !== s.user.id && bk.borrowerId !== s.user.id)) return sendJson(res, 403, { error: 'Not authorized.' });
      if (offer.proposerId === s.user.id) return sendJson(res, 400, { error: 'You cannot accept your own offer.' });
      if (hasOverlap(bk.listingId, offer.startMillis, offer.endMillis, bk.id)) {
        return sendJson(res, 409, { error: 'Dates now conflict with another confirmed booking.' });
      }
      offer.status = 'ACCEPTED';
      Object.assign(bk, {
        rentalUnit: offer.proposedUnit, quantity: offer.proposedQuantity,
        startMillis: offer.startMillis, endMillis: offer.endMillis,
        agreedRentalPrice: offer.proposedPrice, deliveryCharge: offer.proposedDeliveryCharge,
        totalAgreedAmount: offer.proposedPrice + offer.proposedDeliveryCharge + bk.securityDeposit,
        deliveryMode: offer.deliveryMode, pickupLocation: offer.pickupLocation, returnLocation: offer.returnLocation,
        ownerConfirmedTerms: true, borrowerConfirmedTerms: true, status: 'CONFIRMED', updatedAt: Date.now(),
      });
      notify(offer.proposerId, 'OFFER_ACCEPTED', `Offer accepted (${bk.bookingCode})`, 'Booking confirmed and exact handover unlocked.', 'BOOKING_DETAIL', bk.id);
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/offers/reject') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const offer = db.offers.find((o) => o.id === Number(b.offerId));
      if (!offer || offer.status !== 'PENDING') return sendJson(res, 400, { error: 'Offer is not pending.' });
      const bk = db.bookings.find((x) => x.id === offer.bookingId);
      if (!bk || (bk.ownerId !== s.user.id && bk.borrowerId !== s.user.id)) return sendJson(res, 403, { error: 'Not authorized.' });
      offer.status = 'REJECTED';
      if (b.reason) offer.note = `${offer.note} [Declined: ${String(b.reason).trim()}]`.trim();
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/bookings/status') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const bk = db.bookings.find((x) => x.id === Number(b.bookingId));
      if (!bk || (bk.ownerId !== s.user.id && bk.borrowerId !== s.user.id)) return sendJson(res, 403, { error: 'Not authorized.' });
      const next = String(b.status || '');
      const allowed = new Set(['CONFIRMED', 'READY_FOR_PICKUP', 'PICKED_UP', 'ACTIVE_RENTAL', 'RETURN_PENDING', 'RETURNED', 'COMPLETED', 'CANCELLED']);
      if (!allowed.has(next)) return sendJson(res, 400, { error: 'Invalid status transition.' });
      if (next === 'CONFIRMED' && hasOverlap(bk.listingId, bk.startMillis, bk.endMillis, bk.id)) {
        return sendJson(res, 409, { error: 'Overlaps another confirmed booking.' });
      }
      bk.status = next;
      bk.updatedAt = Date.now();
      if (next === 'CONFIRMED') { bk.ownerConfirmedTerms = true; bk.borrowerConfirmedTerms = true; }
      if (next === 'CANCELLED') bk.cancellationReason = String(b.reason || 'Cancelled by participant.').trim();
      if (next === 'COMPLETED') {
        const owner = db.users.find((u) => u.id === bk.ownerId);
        const bor = db.users.find((u) => u.id === bk.borrowerId);
        if (owner) owner.completedRentals += 1;
        if (bor) bor.completedRentals += 1;
      }
      const peerId = bk.ownerId === s.user.id ? bk.borrowerId : bk.ownerId;
      notify(peerId, 'BOOKING_UPDATE', `${bk.bookingCode} updated`, `Status changed to ${next.replace(/_/g, ' ')}.`, 'BOOKING_DETAIL', bk.id);
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/bookings/payment') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const bk = db.bookings.find((x) => x.id === Number(b.bookingId));
      if (!bk || (bk.ownerId !== s.user.id && bk.borrowerId !== s.user.id)) return sendJson(res, 403, { error: 'Not authorized.' });
      bk.paymentStatus = String(b.paymentStatus || bk.paymentStatus);
      bk.depositStatus = String(b.depositStatus || bk.depositStatus);
      bk.paymentNote = String(b.note || bk.paymentNote).trim();
      if (bk.borrowerId === s.user.id && (bk.paymentStatus === 'PAYMENT_ARRANGED_DIRECTLY' || bk.paymentStatus === 'PAID_MANUALLY_CONFIRMED')) {
        bk.borrowerMarkedPaid = true;
      }
      if (bk.ownerId === s.user.id && bk.paymentStatus === 'PAID_MANUALLY_CONFIRMED') {
        bk.ownerConfirmedPayment = true;
      }
      bk.updatedAt = Date.now();
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/bookings/handover') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const bk = db.bookings.find((x) => x.id === Number(b.bookingId));
      if (!bk || (bk.ownerId !== s.user.id && bk.borrowerId !== s.user.id)) return sendJson(res, 403, { error: 'Not authorized.' });
      const phase = b.phase === 'RETURN' ? 'RETURN' : 'PICKUP';
      let rec = db.handovers.find((h) => h.bookingId === bk.id && h.phase === phase);
      if (!rec) {
        rec = { id: nextId('handovers'), bookingId: bk.id, phase, ownerConfirmed: false, borrowerConfirmed: false, ownerConfirmedAt: null, borrowerConfirmedAt: null, photos: [] };
        db.handovers.push(rec);
      }
      rec.powerAndFunctionOk = Boolean(b.powerOk);
      rec.exteriorCleanOk = Boolean(b.exteriorOk);
      rec.accessoriesCompleteOk = Boolean(b.accessoriesOk);
      rec.serialOrIdentityVerified = Boolean(b.idVerified);
      rec.conditionNotes = String(b.notes || '').trim();
      rec.photos = Array.isArray(b.photos) ? b.photos.map(String).slice(0, 6) : rec.photos;
      if (b.confirmNow) {
        if (bk.ownerId === s.user.id) { rec.ownerConfirmed = true; rec.ownerConfirmedAt = Date.now(); }
        if (bk.borrowerId === s.user.id) { rec.borrowerConfirmed = true; rec.borrowerConfirmedAt = Date.now(); }
      }
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    // ── Chat, Notifications, Reviews, Reports, Disputes, Support ───────────────
    if (method === 'POST' && pathname === '/api/messages/send') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const body = String(b.body || '').trim();
      const receiverId = Number(b.receiverId);
      if (!body || !receiverId) return sendJson(res, 400, { error: 'Message and recipient required.' });
      const lo = Math.min(s.user.id, receiverId);
      const hi = Math.max(s.user.id, receiverId);
      const threadKey = b.bookingId
        ? `booking_${Number(b.bookingId)}`
        : b.listingId ? `listing_${Number(b.listingId)}_u${lo}_u${hi}` : `direct_u${lo}_u${hi}`;
      db.messages.push({
        id: nextId('messages'), threadKey,
        listingId: b.listingId ? Number(b.listingId) : null,
        bookingId: b.bookingId ? Number(b.bookingId) : null,
        senderId: s.user.id, receiverId, body, isRead: false, createdAt: Date.now(),
      });
      notify(receiverId, 'MESSAGE', `Message from ${s.user.name}`, body.slice(0, 90), 'CHAT', null);
      saveDb(db);
      return sendJson(res, 201, { threadKey, state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/messages/read') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      db.messages.forEach((m) => { if (m.threadKey === b.threadKey && m.receiverId === s.user.id) m.isRead = true; });
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/notifications/read') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      db.notifications.forEach((n) => {
        if (n.userId === s.user.id && (b.all || n.id === Number(b.id))) n.isRead = true;
      });
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/reviews/submit') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const bk = db.bookings.find((x) => x.id === Number(b.bookingId));
      if (!bk || bk.status !== 'COMPLETED') return sendJson(res, 400, { error: 'Reviews are unlocked only after a booking is Completed.' });
      if (bk.ownerId !== s.user.id && bk.borrowerId !== s.user.id) return sendJson(res, 403, { error: 'Not a booking participant.' });
      if (db.reviews.some((r) => r.bookingId === bk.id && r.reviewerId === s.user.id)) {
        return sendJson(res, 409, { error: 'You already reviewed this booking.' });
      }
      const revieweeId = bk.ownerId === s.user.id ? bk.borrowerId : bk.ownerId;
      const rating = Math.max(1, Math.min(5, Math.round(Number(b.rating) || 5)));
      db.reviews.unshift({
        id: nextId('reviews'), bookingId: bk.id, listingId: bk.listingId,
        reviewerId: s.user.id, revieweeId, reviewerName: s.user.name,
        rating, comment: String(b.comment || '').trim(), isReported: false, createdAt: Date.now(),
      });
      recalcRating(revieweeId);
      saveDb(db);
      return sendJson(res, 201, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/reports/create') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      db.reports.unshift({
        id: nextId('reports'), targetType: String(b.targetType || 'LISTING'),
        targetId: Number(b.targetId) || 0, reporterId: s.user.id,
        reason: String(b.reason || '').trim(), status: 'OPEN', adminNote: '', createdAt: Date.now(),
      });
      saveDb(db);
      return sendJson(res, 201, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/disputes/create') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const bk = db.bookings.find((x) => x.id === Number(b.bookingId));
      if (!bk || (bk.ownerId !== s.user.id && bk.borrowerId !== s.user.id)) return sendJson(res, 403, { error: 'Not authorized.' });
      db.disputes.unshift({
        id: nextId('disputes'), bookingId: bk.id, reporterId: s.user.id,
        reportedUserId: bk.ownerId === s.user.id ? bk.borrowerId : bk.ownerId,
        category: String(b.category || 'INCORRECT_CONDITION'),
        description: String(b.description || '').trim(),
        evidence: String(b.evidence || '').split('|').map((x) => x.trim()).filter(Boolean),
        status: 'OPEN', resolutionDecision: '', resolvedByAdminId: null, createdAt: Date.now(), resolvedAt: null,
      });
      bk.status = 'DISPUTED';
      bk.updatedAt = Date.now();
      saveDb(db);
      return sendJson(res, 201, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/tickets/create') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const id = nextId('tickets');
      db.tickets.unshift({
        id, ticketCode: `SUP-2026-${400 + id}`, userId: s.user.id,
        subject: String(b.subject || '').trim(),
        category: String(b.category || 'Getting Started'),
        description: String(b.description || '').trim(),
        relatedBookingId: b.relatedBookingId ? Number(b.relatedBookingId) : null,
        attachmentLabel: String(b.attachment || '').trim(),
        priority: String(b.priority || 'MEDIUM'),
        status: 'OPEN', assignedAdminId: null, createdAt: Date.now(), updatedAt: Date.now(),
      });
      saveDb(db);
      return sendJson(res, 201, { id, state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/tickets/reply') {
      const s = requireAuth(req, res); if (!s) return;
      const b = await readBody(req);
      const t = db.tickets.find((x) => x.id === Number(b.ticketId));
      if (!t) return sendJson(res, 404, { error: 'Ticket not found.' });
      const isStaff = s.user.role === 'ADMIN' || s.user.role === 'SUPER_ADMIN';
      if (t.userId !== s.user.id && !isStaff) return sendJson(res, 403, { error: 'Not authorized.' });
      const isInternal = Boolean(b.isInternal) && isStaff;
      db.supportMessages.push({
        id: nextId('supportMessages'), ticketId: t.id, senderId: s.user.id, senderName: s.user.name,
        isStaff, isInternal, body: String(b.body || '').trim(), createdAt: Date.now(),
      });
      t.updatedAt = Date.now();
      if (isStaff && !isInternal) {
        notify(t.userId, 'SUPPORT_RESPONSE', `Reply on ${t.ticketCode}`, 'Support staff replied to your ticket.', 'SUPPORT', t.id);
      }
      saveDb(db);
      return sendJson(res, 201, { state: buildStatePayload(s.user) });
    }

    // ── Admin & Super Admin Routes (strict RBAC + immutable audit logs) ────────
    if (method === 'POST' && pathname === '/api/admin/user-suspend') {
      const s = requireAdmin(req, res); if (!s) return;
      const b = await readBody(req);
      const u = db.users.find((x) => x.id === Number(b.userId));
      if (!u || u.id === s.user.id) return sendJson(res, 400, { error: 'Invalid target user.' });
      if (u.role === 'SUPER_ADMIN' && s.user.role !== 'SUPER_ADMIN') return sendJson(res, 403, { error: 'Cannot suspend Super Admin.' });
      const prev = u.isSuspended ? 'SUSPENDED' : 'ACTIVE';
      u.isSuspended = Boolean(b.suspend);
      u.suspensionReason = String(b.reason || '').trim();
      appendAudit(s.user, u.isSuspended ? 'USER_SUSPENDED' : 'USER_REACTIVATED', 'profile', u.id, prev, `${u.isSuspended ? 'SUSPENDED' : 'ACTIVE'}: ${u.suspensionReason}`);
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/admin/user-role') {
      const s = requireSuperAdmin(req, res); if (!s) return;
      const b = await readBody(req);
      const u = db.users.find((x) => x.id === Number(b.userId));
      if (!u || u.id === s.user.id) return sendJson(res, 400, { error: 'Cannot change your own role.' });
      if (!['USER', 'ADMIN', 'SUPER_ADMIN'].includes(b.role)) return sendJson(res, 400, { error: 'Invalid role.' });
      const prev = u.role;
      u.role = b.role;
      appendAudit(s.user, 'USER_ROLE_CHANGED', 'profile', u.id, prev, u.role);
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/admin/listing-moderate') {
      const s = requireAdmin(req, res); if (!s) return;
      const b = await readBody(req);
      const l = db.listings.find((x) => x.id === Number(b.listingId));
      if (!l) return sendJson(res, 404, { error: 'Listing not found.' });
      const prev = l.status;
      l.status = String(b.status || l.status);
      l.moderationNote = String(b.note || '').trim();
      appendAudit(s.user, 'LISTING_MODERATED', 'listing', l.id, prev, `${l.status} (${l.moderationNote})`);
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/admin/report-resolve') {
      const s = requireAdmin(req, res); if (!s) return;
      const b = await readBody(req);
      const r = db.reports.find((x) => x.id === Number(b.reportId));
      if (!r) return sendJson(res, 404, { error: 'Report not found.' });
      const prev = r.status;
      r.status = String(b.status || 'ACTIONED');
      r.adminNote = String(b.note || '').trim();
      appendAudit(s.user, 'REPORT_RESOLVED', 'report', r.id, prev, r.status);
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/admin/dispute-resolve') {
      const s = requireAdmin(req, res); if (!s) return;
      const b = await readBody(req);
      const d = db.disputes.find((x) => x.id === Number(b.disputeId));
      if (!d) return sendJson(res, 404, { error: 'Dispute not found.' });
      const prev = d.status;
      d.status = String(b.status || 'RESOLVED');
      d.resolutionDecision = String(b.decision || '').trim();
      d.resolvedByAdminId = s.user.id;
      if (d.status === 'RESOLVED' || d.status === 'DISMISSED') d.resolvedAt = Date.now();
      appendAudit(s.user, 'DISPUTE_UPDATED', 'dispute', d.id, prev, `${d.status}: ${d.resolutionDecision}`);
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/admin/ticket-status') {
      const s = requireAdmin(req, res); if (!s) return;
      const b = await readBody(req);
      const t = db.tickets.find((x) => x.id === Number(b.ticketId));
      if (!t) return sendJson(res, 404, { error: 'Ticket not found.' });
      const prev = t.status;
      t.status = String(b.status || t.status);
      t.assignedAdminId = s.user.id;
      t.updatedAt = Date.now();
      appendAudit(s.user, 'TICKET_UPDATED', 'support_ticket', t.id, prev, t.status);
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/admin/category-save') {
      const s = requireAdmin(req, res); if (!s) return;
      const b = await readBody(req);
      if (b.id && Number(b.id) > 0) {
        const c = db.categories.find((x) => x.id === Number(b.id));
        if (!c) return sendJson(res, 404, { error: 'Category not found.' });
        c.name = String(b.name || c.name).trim();
        c.subcategoriesCsv = String(b.subcategoriesCsv || '').trim();
        c.description = String(b.description || '').trim();
        c.isActive = b.isActive !== false;
        appendAudit(s.user, 'CATEGORY_UPDATED', 'category', c.id, '', c.name);
      } else {
        const c = {
          id: nextId('categories'),
          slug: String(b.slug || b.name || 'cat').toLowerCase().replace(/[^a-z0-9]+/g, '-'),
          name: String(b.name || '').trim(),
          subcategoriesCsv: String(b.subcategoriesCsv || '').trim(),
          description: String(b.description || '').trim(),
          sortOrder: db.categories.length + 1, isActive: b.isActive !== false,
        };
        db.categories.push(c);
        appendAudit(s.user, 'CATEGORY_CREATED', 'category', c.id, '', c.name);
      }
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/admin/faq-save') {
      const s = requireSuperAdmin(req, res); if (!s) return;
      const b = await readBody(req);
      if (b.id && Number(b.id) > 0) {
        const f = db.faqs.find((x) => x.id === Number(b.id));
        if (!f) return sendJson(res, 404, { error: 'FAQ not found.' });
        f.category = String(b.category || f.category).trim();
        f.question = String(b.question || f.question).trim();
        f.answer = String(b.answer || f.answer).trim();
        f.isPublished = b.isPublished !== false;
        appendAudit(s.user, 'FAQ_UPDATED', 'faq', f.id, '', f.question);
      } else {
        const f = {
          id: nextId('faqs'),
          category: String(b.category || 'Getting Started').trim(),
          question: String(b.question || '').trim(),
          answer: String(b.answer || '').trim(),
          sortOrder: db.faqs.length + 1, isPublished: b.isPublished !== false,
        };
        db.faqs.push(f);
        appendAudit(s.user, 'FAQ_CREATED', 'faq', f.id, '', f.question);
      }
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/admin/faq-delete') {
      const s = requireSuperAdmin(req, res); if (!s) return;
      const b = await readBody(req);
      db.faqs = db.faqs.filter((x) => x.id !== Number(b.id));
      appendAudit(s.user, 'FAQ_DELETED', 'faq', b.id, 'exists', 'deleted');
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'POST' && pathname === '/api/admin/setting-save') {
      const s = requireSuperAdmin(req, res); if (!s) return;
      const b = await readBody(req);
      const st = db.settings.find((x) => x.settingKey === b.key);
      if (!st) return sendJson(res, 404, { error: 'Setting not found.' });
      const prev = st.settingValue;
      st.settingValue = String(b.value ?? '');
      st.updatedBy = s.user.email;
      appendAudit(s.user, 'SETTING_UPDATED', 'platform_setting', st.settingKey, prev, st.settingValue);
      saveDb(db);
      return sendJson(res, 200, { state: buildStatePayload(s.user) });
    }

    if (method === 'GET' && pathname === '/api/admin/payments.csv') {
      const s = requireAdmin(req, res); if (!s) return;
      const rows = [
        ['BookingCode', 'Listing', 'Owner', 'Borrower', 'Status', 'PaymentStatus(SelfReported)', 'RentalINR', 'DeliveryINR', 'DepositINR', 'TotalINR', 'DepositStatus'].join(','),
        ...db.bookings.map((b) => [
          b.bookingCode,
          db.listings.find((l) => l.id === b.listingId)?.itemName || '',
          db.users.find((u) => u.id === b.ownerId)?.name || '',
          db.users.find((u) => u.id === b.borrowerId)?.name || '',
          b.status, b.paymentStatus, b.agreedRentalPrice, b.deliveryCharge, b.securityDeposit, b.totalAgreedAmount, b.depositStatus,
        ].map(csvEscape).join(',')),
      ].join('\n');
      res.writeHead(200, {
        'Content-Type': 'text/csv; charset=utf-8',
        'Content-Disposition': 'attachment; filename="sharespace-payments.csv"',
      });
      res.end(rows);
      return;
    }

    // ── Static Web Files ───────────────────────────────────────────────────────
    const staticMap = {
      '/': ['index.html', 'text/html; charset=utf-8'],
      '/index.html': ['index.html', 'text/html; charset=utf-8'],
      '/styles.css': ['styles.css', 'text/css; charset=utf-8'],
      '/app.js': ['app.js', 'application/javascript; charset=utf-8'],
      '/favicon.svg': ['favicon.svg', 'image/svg+xml; charset=utf-8'],
    };
    const hit = staticMap[pathname] || (!pathname.startsWith('/api/') ? staticMap['/'] : null);
    if (hit) {
      const full = path.join(WEB_DIR, hit[0]);
      if (fs.existsSync(full)) {
        res.writeHead(200, { 'Content-Type': hit[1], 'Cache-Control': 'no-cache' });
        fs.createReadStream(full).pipe(res);
        return;
      }
    }

    sendJson(res, 404, { error: 'Route not found.' });
  } catch (err) {
    console.error('Request error:', err);
    sendJson(res, 500, { error: 'Internal server error.' });
  }
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`SHARESPACE server running on http://0.0.0.0:${PORT}`);
});
