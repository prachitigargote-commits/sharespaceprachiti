// SHARESPACE Interactive Web Application
// Uses strict HTML escaping for all dynamic text and calls verified server /api/* endpoints.

const $app = document.getElementById('app');
const $modal = document.getElementById('modal-root');
const $toast = document.getElementById('toast-root');

const DAY_MS = 86_400_000;
const UNIT_META = {
  HOURLY: { label: 'Hourly', short: 'hr', ms: 3_600_000 },
  DAILY: { label: 'Daily', short: 'day', ms: DAY_MS },
  WEEKLY: { label: 'Weekly', short: 'wk', ms: 7 * DAY_MS },
  MONTHLY: { label: 'Monthly', short: 'mo', ms: 30 * DAY_MS },
};
const DELIVERY_LABELS = {
  SELF_PICKUP: 'Self Pickup',
  OWNER_DELIVERY: 'Owner Delivery',
  ALT_PICKUP: 'Alternate Pickup Point',
  ALT_RETURN: 'Alternate Return Point',
  OWNER_COLLECTION: 'Owner Collection',
};
const CONDITION_LABELS = {
  LIKE_NEW: 'Like New',
  EXCELLENT: 'Excellent',
  GOOD: 'Good',
  FAIR: 'Fair',
};
const LIFECYCLE = [
  'REQUEST_SUBMITTED', 'AWAITING_OWNER_RESPONSE', 'NEGOTIATING', 'ACCEPTED',
  'CONFIRMED', 'READY_FOR_PICKUP', 'PICKED_UP', 'ACTIVE_RENTAL',
  'RETURN_PENDING', 'RETURNED', 'COMPLETED',
];
const PAYMENT_LABELS = {
  NOT_REQUIRED: 'Not Required',
  AWAITING_PAYMENT: 'Awaiting Payment',
  PAYMENT_ARRANGED_DIRECTLY: 'Payment Arranged Directly',
  PAID_MANUALLY_CONFIRMED: 'Paid — Manually Confirmed',
  REFUNDED: 'Refunded',
  PAYMENT_DISPUTED: 'Payment Disputed',
};
const DISPUTE_CATS = [
  ['DAMAGED_ITEM', 'Damaged Item'],
  ['MISSING_ITEM', 'Missing Item'],
  ['LATE_RETURN', 'Late Return'],
  ['INCORRECT_CONDITION', 'Incorrect Item Condition'],
  ['PAYMENT_ISSUE', 'Payment Issue'],
  ['MISLEADING_LISTING', 'Misleading Listing'],
  ['MISCONDUCT', 'Misconduct'],
];
const HELP_TOPICS = [
  'All', 'Getting Started', 'Listing Items', 'Borrowing & Renting',
  'Pricing & Negotiation', 'Pickup & Return', 'Payments & Deposits',
  'Cancellations', 'Disputes & Damages', 'Safety & Trust', 'Account & Technical',
];
const ADMIN_SECTIONS = [
  ['OVERVIEW', 'Overview'], ['USERS', 'Users'], ['LISTINGS', 'Listings'],
  ['BOOKINGS', 'Bookings'], ['PAYMENTS', 'Payments'], ['DISPUTES', 'Disputes'],
  ['SUPPORT', 'Support'], ['ANALYTICS', 'Analytics'], ['CATEGORIES', 'Categories'],
  ['FAQS', 'FAQs'], ['SETTINGS', 'Settings'], ['AUDIT_LOGS', 'Audit Logs'],
];
const HERO_OBJECTS = [
  { key: 'photo_dslr', title: 'DSLR Camera', listingId: 1, tag: 'Cameras & Photo' },
  { key: 'photo_laptop', title: 'Laptop', listingId: 2, tag: 'Electronics & Tech' },
  { key: 'photo_drill', title: 'Drill Machine', listingId: 3, tag: 'Tools & DIY' },
  { key: 'photo_headphones', title: 'Headphones', listingId: 4, tag: 'Audio & Studio' },
  { key: 'photo_guitar', title: 'Instrument', listingId: 5, tag: 'Musical Instruments' },
  { key: 'vector_books', title: 'Books', listingId: 7, tag: 'Free Sharing' },
  { key: 'photo_tent', title: 'Sports & Camp', listingId: 6, tag: 'Camping & Travel' },
];
const MEDIA_PRESETS = [
  ['photo_dslr', 'DSLR Camera'], ['photo_laptop', 'Slate Laptop'], ['photo_drill', 'Cordless Drill'],
  ['photo_headphones', 'Headphones'], ['photo_guitar', 'Acoustic Guitar'], ['photo_tent', 'Dome Tent'],
  ['vector_books', 'Book Bundle'], ['vector_projector', 'LED Projector'], ['vector_bicycle', 'Hybrid Bicycle'],
  ['vector_espresso', 'Espresso Press'], ['vector_sports', 'Badminton Set'], ['vector_furniture', 'Oak Table'],
];

// App UI state (in-memory; session token also stored in-memory + HttpOnly cookie)
const ui = {
  data: null,
  token: null,
  route: { name: 'home' },
  darkMode: false,
  reducedMotion: false,
  static3D: false,
  heroIdx: 0,
  heroTiltX: 4,
  heroTiltY: -8,
  benefitTab: 0,
  faqExpanded: null,
  // Discover filters
  q: '',
  catId: null,
  freeOnly: false,
  unitFilter: '',
  conditionFilter: '',
  areaFilter: '',
  maxPrice: 20000,
  availOnly: false,
  sortBy: 'featured',
  showMap: false,
  smartExplain: '',
  // Bookings & Help tabs
  bookingsTab: 0,
  helpTab: 0,
  helpTopic: 'All',
  helpQuery: '',
  activeTicketId: null,
  activeThreadKey: null,
  chatPeerId: null,
  chatListingId: null,
  chatBookingId: null,
  reviewsTab: 0,
  // Admin state
  adminSection: 'OVERVIEW',
  adminListingsTab: 0,
  adminQuery: '',
  adminBookingStatus: 'ALL',
  adminTicketId: null,
  adminAnalyticsRange: 2,
  // Auth state
  authMode: 'LOGIN',
  resetIssuedCode: null,
  // Item detail selection
  detailUnit: 'DAILY',
  detailQty: 1,
  detailDayOffset: 1,
  detailHour: 10,
  detailDelivery: 'SELF_PICKUP',
  detailConflict: false,
  lifecycleExpanded: false,
  // Toast timer
  toastTimer: null,
};

// ── Escaping & Formatting ───────────────────────────────────────────────────────────────────────

function esc(v) {
  return String(v ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function inr(n) {
  return '₹' + Math.round(Number(n) || 0).toLocaleString('en-IN');
}

function fmtDate(ms) {
  return new Date(ms).toLocaleDateString('en-IN', { day: '2-digit', month: 'short' });
}

function fmtDateFull(ms) {
  return new Date(ms).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
}

function fmtDateTime(ms) {
  return new Date(ms).toLocaleString('en-IN', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' });
}

function fmtRel(ms) {
  const mins = Math.floor((Date.now() - ms) / 60000);
  if (mins < 1) return 'Just now';
  if (mins < 60) return `${mins}m ago`;
  const hrs = Math.floor(mins / 60);
  if (hrs < 24) return `${hrs}h ago`;
  const days = Math.floor(hrs / 24);
  if (days < 7) return `${days}d ago`;
  return fmtDate(ms);
}

function haversineKm(lat1, lon1, lat2, lon2) {
  const R = 6371;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLon = ((lon2 - lon1) * Math.PI) / 180;
  const a = Math.sin(dLat / 2) ** 2 + Math.cos((lat1 * Math.PI) / 180) * Math.cos((lat2 * Math.PI) / 180) * Math.sin(dLon / 2) ** 2;
  return Math.round(R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * 10) / 10;
}

function labelize(s) {
  return String(s || '').replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, (c) => c.toUpperCase());
}

function primaryPrice(l) {
  if (l.sharingType === 'FREE') return 'Free';
  if (l.supportsDaily && l.priceDaily > 0) return `${inr(l.priceDaily)} / day`;
  if (l.supportsHourly && l.priceHourly > 0) return `${inr(l.priceHourly)} / hr`;
  if (l.supportsWeekly && l.priceWeekly > 0) return `${inr(l.priceWeekly)} / wk`;
  if (l.supportsMonthly && l.priceMonthly > 0) return `${inr(l.priceMonthly)} / mo`;
  return 'Free';
}

function supportedUnits(l) {
  const list = [];
  if (l.supportsHourly) list.push('HOURLY');
  if (l.supportsDaily) list.push('DAILY');
  if (l.supportsWeekly) list.push('WEEKLY');
  if (l.supportsMonthly) list.push('MONTHLY');
  return list.length ? list : ['DAILY'];
}

function priceFor(l, unit) {
  if (l.sharingType === 'FREE') return 0;
  if (unit === 'HOURLY') return l.priceHourly || 0;
  if (unit === 'WEEKLY') return l.priceWeekly || 0;
  if (unit === 'MONTHLY') return l.priceMonthly || 0;
  return l.priceDaily || 0;
}

function setting(key, fallback = '') {
  return ui.data?.settings?.find((s) => s.settingKey === key)?.settingValue ?? fallback;
}

function userById(id) { return ui.data?.users?.find((u) => u.id === id); }
function catById(id) { return ui.data?.categories?.find((c) => c.id === id); }
function listingById(id) { return ui.data?.listings?.find((l) => l.id === id); }
function isAdmin() { const r = ui.data?.currentUser?.role; return r === 'ADMIN' || r === 'SUPER_ADMIN'; }
function isSuperAdmin() { return ui.data?.currentUser?.role === 'SUPER_ADMIN'; }

function statusTone(st) {
  if (['COMPLETED', 'RETURNED', 'CONFIRMED', 'ACCEPTED', 'ACTIVE', 'RESOLVED', 'DISMISSED', 'PAID_MANUALLY_CONFIRMED', 'NOT_REQUIRED', 'CLOSED'].includes(st)) return 'tone-success';
  if (['ACTIVE_RENTAL', 'PICKED_UP', 'READY_FOR_PICKUP', 'IN_PROGRESS', 'UNDER_REVIEW', 'PAYMENT_ARRANGED_DIRECTLY', 'REFUNDED'].includes(st)) return 'tone-info';
  if (['CANCELLED', 'DISPUTED', 'REJECTED', 'SUSPENDED', 'DELETED', 'PAYMENT_DISPUTED', 'OPEN'].includes(st)) return 'tone-danger';
  return 'tone-warning';
}

function toast(msg) {
  $toast.innerHTML = `<div class="toast">${esc(msg)}</div>`;
  clearTimeout(ui.toastTimer);
  ui.toastTimer = setTimeout(() => { $toast.innerHTML = ''; }, 3200);
}

// ── Architectural Studio SVG Vectors for the 6 non-photo listings ───────────────────────────────

function brandLogoHtml(size = 28) {
  return `<img src="/media/brand_logo.jpg" alt="SHARESPACE logo" width="${size}" height="${size}" class="brand-mark" style="width:${size}px;height:${size}px" referrerpolicy="no-referrer" />`;
}

function mediaHtml(key, alt) {
  if (key && key.startsWith('photo_')) {
    return `<img src="/media/${esc(key)}.jpg" alt="${esc(alt)}" loading="lazy" referrerpolicy="no-referrer" />`;
  }
  if (key && /^data:image\/(png|jpeg|jpg|webp|gif);base64,[A-Za-z0-9+/=]+$/.test(key)) {
    return `<img src="${esc(key)}" alt="${esc(alt)}" />`;
  }
  const inner = {
    vector_books: `
      <ellipse cx="200" cy="224" rx="118" ry="18" fill="#1a1e22" opacity="0.16"/>
      <rect x="92" y="180" width="216" height="32" rx="4" fill="#2c3a47"/>
      <rect x="116" y="186" width="182" height="20" rx="2" fill="#f5f3ec"/>
      <rect x="92" y="180" width="32" height="32" fill="#2c3a47"/>
      <rect x="102" y="145" width="196" height="32" rx="4" fill="#0e6b5d"/>
      <rect x="124" y="151" width="164" height="20" rx="2" fill="#f5f3ec"/>
      <rect x="102" y="145" width="30" height="32" fill="#0e6b5d"/>
      <rect x="114" y="110" width="176" height="32" rx="4" fill="#6e5137"/>
      <rect x="134" y="116" width="146" height="20" rx="2" fill="#f5f3ec"/>
      <rect x="114" y="110" width="28" height="32" fill="#6e5137"/>
      <rect x="128" y="76" width="150" height="31" rx="4" fill="#8b847a"/>
      <rect x="146" y="82" width="122" height="19" rx="2" fill="#f5f3ec"/>`,
    vector_projector: `
      <polygon points="150,168 0,76 0,248" fill="#ffffff" opacity="0.22"/>
      <ellipse cx="200" cy="225" rx="108" ry="16" fill="#1a1e22" opacity="0.18"/>
      <rect x="106" y="128" width="188" height="84" rx="12" fill="#232f3a"/>
      <rect x="106" y="128" width="188" height="18" rx="9" fill="#32414f"/>
      <circle cx="158" cy="174" r="28" fill="#0a0f14"/>
      <circle cx="158" cy="174" r="23" fill="none" stroke="#a88743" stroke-width="2.5"/>
      <circle cx="158" cy="174" r="18" fill="#1b4d55"/>
      <circle cx="151" cy="167" r="4.5" fill="#fff" opacity="0.6"/>
      <line x1="214" y1="156" x2="214" y2="196" stroke="#526270" stroke-width="3" stroke-linecap="round"/>
      <line x1="228" y1="156" x2="228" y2="196" stroke="#526270" stroke-width="3" stroke-linecap="round"/>
      <line x1="242" y1="156" x2="242" y2="196" stroke="#526270" stroke-width="3" stroke-linecap="round"/>
      <line x1="256" y1="156" x2="256" y2="196" stroke="#526270" stroke-width="3" stroke-linecap="round"/>
      <line x1="270" y1="156" x2="270" y2="196" stroke="#526270" stroke-width="3" stroke-linecap="round"/>`,
    vector_bicycle: `
      <ellipse cx="200" cy="232" rx="135" ry="12" fill="#1a1e22" opacity="0.16"/>
      <circle cx="122" cy="182" r="46" fill="none" stroke="#242e38" stroke-width="6"/>
      <circle cx="278" cy="182" r="46" fill="none" stroke="#242e38" stroke-width="6"/>
      <circle cx="122" cy="182" r="39" fill="none" stroke="#9ea6ad" stroke-width="1.5"/>
      <circle cx="278" cy="182" r="39" fill="none" stroke="#9ea6ad" stroke-width="1.5"/>
      <polyline points="122,182 188,186 248,126 168,126 122,182" fill="none" stroke="#0e6b5d" stroke-width="5.5" stroke-linejoin="round"/>
      <line x1="188" y1="186" x2="168" y2="126" stroke="#0e6b5d" stroke-width="5.5"/>
      <line x1="248" y1="126" x2="278" y2="182" stroke="#242e38" stroke-width="5"/>
      <line x1="152" y1="112" x2="184" y2="112" stroke="#6e5137" stroke-width="7" stroke-linecap="round"/>
      <line x1="168" y1="126" x2="168" y2="112" stroke="#242e38" stroke-width="4"/>
      <line x1="248" y1="126" x2="266" y2="108" stroke="#242e38" stroke-width="4.5" stroke-linecap="round"/>`,
    vector_espresso: `
      <ellipse cx="200" cy="224" rx="92" ry="14" fill="#1a1e22" opacity="0.17"/>
      <rect x="134" y="200" width="128" height="17" rx="5" fill="#232d36"/>
      <rect x="220" y="102" width="18" height="100" rx="4" fill="#2f3b46"/>
      <rect x="160" y="102" width="78" height="17" rx="4" fill="#2f3b46"/>
      <line x1="176" y1="106" x2="112" y2="62" stroke="#a2a9af" stroke-width="5.5" stroke-linecap="round"/>
      <line x1="130" y1="74" x2="98" y2="52" stroke="#6e5137" stroke-width="11" stroke-linecap="round"/>
      <rect x="162" y="119" width="38" height="40" rx="4" fill="#bfc5c9"/>
      <circle cx="181" cy="100" r="11" fill="#a88743"/>
      <circle cx="181" cy="100" r="7" fill="#f5f3ec"/>
      <rect x="166" y="173" width="30" height="27" rx="5" fill="#faf8f3"/>
      <rect x="264" y="148" width="28" height="58" rx="6" fill="#424b54"/>
      <rect x="264" y="164" width="28" height="24" fill="#6e5137"/>`,
    vector_sports: `
      <ellipse cx="200" cy="228" rx="116" ry="14" fill="#1a1e22" opacity="0.16"/>
      <line x1="168" y1="146" x2="232" y2="218" stroke="#242e38" stroke-width="4.5" stroke-linecap="round"/>
      <line x1="210" y1="194" x2="232" y2="218" stroke="#6e5137" stroke-width="9" stroke-linecap="round"/>
      <ellipse cx="164" cy="112" rx="40" ry="50" fill="none" stroke="#242e38" stroke-width="6"/>
      <line x1="232" y1="146" x2="168" y2="218" stroke="#242e38" stroke-width="4.5" stroke-linecap="round"/>
      <line x1="190" y1="194" x2="168" y2="218" stroke="#6e5137" stroke-width="9" stroke-linecap="round"/>
      <ellipse cx="236" cy="114" rx="40" ry="50" fill="none" stroke="#0e6b5d" stroke-width="6"/>
      <circle cx="294" cy="206" r="8" fill="#f7f6f3" stroke="#586358" stroke-width="2"/>`,
    vector_furniture: `
      <ellipse cx="200" cy="228" rx="126" ry="13" fill="#1a1e22" opacity="0.16"/>
      <line x1="108" y1="144" x2="90" y2="222" stroke="#242e38" stroke-width="5.5" stroke-linecap="round"/>
      <line x1="292" y1="144" x2="310" y2="222" stroke="#242e38" stroke-width="5.5" stroke-linecap="round"/>
      <line x1="126" y1="144" x2="114" y2="210" stroke="#4a5560" stroke-width="4" stroke-linecap="round"/>
      <line x1="274" y1="144" x2="286" y2="210" stroke="#4a5560" stroke-width="4" stroke-linecap="round"/>
      <line x1="98" y1="184" x2="302" y2="184" stroke="#242e38" stroke-width="3"/>
      <polygon points="88,128 312,128 332,150 68,150" fill="#c4a882"/>
      <rect x="68" y="150" width="264" height="10" fill="#9e815d"/>
      <rect x="184" y="102" width="32" height="32" rx="8" fill="#5e6b5a"/>`,
  }[key] || '';

  return `<svg viewBox="0 0 400 300" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="${esc(alt)}">
    <defs>
      <linearGradient id="bg_${esc(key)}" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="#ece9e2"/>
        <stop offset="68%" stop-color="#dfdacf"/>
        <stop offset="68.1%" stop-color="#d2cdc1"/>
        <stop offset="100%" stop-color="#c6c0b3"/>
      </linearGradient>
    </defs>
    <rect width="400" height="300" fill="url(#bg_${esc(key)})"/>
    ${inner}
  </svg>`;
}

// ── API Client ──────────────────────────────────────────────────────────────────────────────────

async function api(url, opts = {}) {
  const headers = { 'Content-Type': 'application/json', 'X-Requested-With': 'SHARESPACE', ...(opts.headers || {}) };
  if (ui.token) headers.Authorization = `Bearer ${ui.token}`;
  const res = await fetch(url, { ...opts, headers, credentials: 'same-origin' });
  const json = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(json.error || `Request failed (${res.status})`);
  if (json.token) ui.token = json.token;
  if (json.state) ui.data = json.state;
  return json;
}

async function loadState() {
  ui.data = await api('/api/state', { method: 'GET' });
  render();
}

// ── Local Smart Assistant Helpers (backed by real catalog data; NEVER auto-sends) ───────────────

function parseNaturalSearch(query) {
  const q = query.toLowerCase().trim();
  const notes = [];
  let freeOnly = false;
  if (q.includes('free') || q.includes('no cost')) { freeOnly = true; notes.push('Free sharing'); }
  let unit = '';
  if (q.includes('hour')) { unit = 'HOURLY'; notes.push('Hourly'); }
  else if (q.includes('week')) { unit = 'WEEKLY'; notes.push('Weekly'); }
  else if (q.includes('month')) { unit = 'MONTHLY'; notes.push('Monthly'); }
  else if (q.includes('day') || q.includes('weekend')) { unit = 'DAILY'; notes.push('Daily'); }
  const pm = q.match(/(?:under|below|max|less than)\s*₹?\s*(\d{2,6})/);
  const maxPrice = pm ? Number(pm[1]) : 20000;
  if (pm) notes.push(`Max ${inr(maxPrice)}`);
  const areas = ['koregaon park', 'kothrud', 'baner', 'balewadi', 'viman nagar', 'hinjewadi', 'shivajinagar', 'wakad', 'aundh', 'kalyani nagar', 'fc road', 'kharadi', 'hadapsar', 'magarpatta', 'deccan', 'camp'];
  const area = areas.find((a) => q.includes(a)) || '';
  if (area) notes.push(`Near ${area[0].toUpperCase() + area.slice(1)}`);
  const cat = suggestCategory(q);
  if (cat) notes.push(`Category: ${cat.name}`);
  const stripped = q
    .replace(/(?:under|below|max|less than)\s*₹?\s*(\d{2,6})/g, ' ')
    .replace(/\b(free|paid|hourly|daily|weekly|monthly|near|in|around|under|below|for|a|an|the|borrow|rent|need|want|looking|weekend|day|days|hours)\b/g, ' ')
    .replace(area || '___', ' ')
    .replace(/\s+/g, ' ')
    .trim();
  return { keywords: stripped, catId: cat?.id || null, freeOnly, unit, maxPrice, area, explanation: notes.length ? `Applied smart filters: ${notes.join(' · ')}` : `Searching "${query}"` };
}

function suggestCategory(text) {
  const lower = String(text || '').toLowerCase();
  const kw = {
    cameras: ['camera', 'dslr', 'lens', 'canon', 'sony', 'photo', 'tripod'],
    electronics: ['laptop', 'macbook', 'headphone', 'audio', 'monitor', 'tablet'],
    tools: ['drill', 'bosch', 'tool', 'hammer', 'saw', 'ladder'],
    music: ['guitar', 'yamaha', 'piano', 'keyboard', 'mic', 'instrument'],
    travel: ['tent', 'camp', 'trek', 'backpack', 'luggage'],
    books: ['book', 'typography', 'design', 'novel', 'study', 'library'],
    events: ['projector', 'benq', 'screen', 'party', 'event'],
    mobility: ['bike', 'bicycle', 'cycle', 'triban', 'helmet'],
    appliances: ['espresso', 'coffee', 'flair', 'vacuum', 'mixer'],
    sports: ['badminton', 'yonex', 'tennis', 'racquet', 'fitness'],
    furniture: ['table', 'oak', 'chair', 'desk', 'folding'],
    other: ['soldering', 'sewing', 'craft', 'kit'],
  };
  let best = null; let bestScore = 0;
  for (const [slug, words] of Object.entries(kw)) {
    const score = words.filter((w) => lower.includes(w)).length;
    if (score > bestScore) { bestScore = score; best = slug; }
  }
  return best ? ui.data.categories.find((c) => c.slug === best) : null;
}

function analyzeRisk(l) {
  const flags = [];
  if ((l.description || '').trim().length < 30) flags.push('Short description (< 30 chars)');
  if (l.sharingType === 'PAID' && l.priceDaily > 0 && l.securityDeposit > l.priceDaily * 20) flags.push('High security deposit vs daily rate');
  if (l.sharingType === 'PAID' && !l.priceDaily && !l.priceHourly && !l.priceWeekly && !l.priceMonthly) flags.push('Paid listing with zero rate');
  if ((l.exactPickupAddress || '').trim().length < 8) flags.push('Incomplete pickup address');
  return { level: flags.length >= 2 ? 'HIGH' : flags.length === 1 ? 'MEDIUM' : 'LOW', flags };
}

// ── Navigation ──────────────────────────────────────────────────────────────────────────────────

function go(name, params = {}) {
  const authRoutes = new Set(['dashboard', 'edit-profile', 'list-form', 'my-listings', 'favorites', 'bookings', 'booking-detail', 'negotiation', 'chat', 'notifications', 'reviews', 'settings']);
  if (name === 'admin') {
    if (!isAdmin()) {
      toast(ui.data?.currentUser ? 'Administrator access required.' : 'Sign in as an administrator to open the Control Center.');
      if (!ui.data?.currentUser) {
        ui.authMode = ui.data?.superAdminClaimed ? 'LOGIN' : 'CLAIM_ADMIN';
        ui.route = { name: 'auth' };
        render();
      }
      return;
    }
    if (params.section) ui.adminSection = params.section;
  } else if (authRoutes.has(name) && !ui.data?.currentUser) {
    toast('Sign in or create an account to continue.');
    ui.authMode = 'LOGIN';
    ui.route = { name: 'auth' };
    render();
    return;
  }

  if (name === 'auth' && params.mode) ui.authMode = params.mode;
  if (name === 'discover') {
    if ('catId' in params) ui.catId = params.catId;
    if ('freeOnly' in params) ui.freeOnly = params.freeOnly;
    if ('q' in params) ui.q = params.q;
  }
  if (name === 'bookings' && params.tab != null) ui.bookingsTab = params.tab;
  if (name === 'help') {
    if (params.tab != null) ui.helpTab = params.tab;
    if ('ticketId' in params) ui.activeTicketId = params.ticketId;
  }
  if (name === 'chat') {
    if ('threadKey' in params) ui.activeThreadKey = params.threadKey;
    if ('peerId' in params) ui.chatPeerId = params.peerId;
    if ('listingId' in params) ui.chatListingId = params.listingId;
    if ('bookingId' in params) ui.chatBookingId = params.bookingId;
    if (ui.activeThreadKey) {
      api('/api/messages/read', { method: 'POST', body: JSON.stringify({ threadKey: ui.activeThreadKey }) }).catch(() => {});
    }
  }
  if (name === 'item' && params.id) {
    const l = listingById(params.id);
    if (l) {
      ui.detailUnit = supportedUnits(l)[0];
      ui.detailQty = 1;
      ui.detailDayOffset = 1;
      ui.detailDelivery = 'SELF_PICKUP';
      checkDetailConflict(l.id);
    }
    api('/api/listings/view', { method: 'POST', body: JSON.stringify({ listingId: params.id }) }).catch(() => {});
  }

  ui.route = { name, ...params };
  window.scrollTo({ top: 0, behavior: 'instant' });
  render();
}

async function checkDetailConflict(listingId) {
  const start = computeStartMillis(ui.detailDayOffset, ui.detailUnit === 'HOURLY' ? ui.detailHour : 10);
  const end = start + ui.detailQty * UNIT_META[ui.detailUnit].ms;
  try {
    const r = await api(`/api/bookings/conflict?listingId=${listingId}&startMillis=${start}&endMillis=${end}`, { method: 'GET' });
    ui.detailConflict = Boolean(r.conflict);
    const el = document.getElementById('conflict-indicator');
    if (el) {
      el.className = `notice ${ui.detailConflict ? 'notice-danger' : 'notice-success'}`;
      el.textContent = ui.detailConflict
        ? 'Conflict detected: overlaps an already confirmed or active booking.'
        : 'Selected window is available (no confirmed overlap).';
    }
  } catch { /* ignore */ }
}

function computeStartMillis(dayOffset, hour) {
  const d = new Date(Date.now() + dayOffset * DAY_MS);
  d.setHours(hour, 0, 0, 0);
  return d.getTime();
}

// ── Reusable Components ─────────────────────────────────────────────────────────────────────────

function listingCardHtml(l) {
  const owner = userById(l.ownerId);
  const cat = catById(l.categoryId);
  const saved = ui.data.favoriteIds.includes(l.id);
  const isFree = l.sharingType === 'FREE';
  return `<article class="listing-card" data-open-item="${l.id}">
    <div class="listing-media">
      ${mediaHtml(l.imageKey, l.itemName)}
      <button class="fav-btn ${saved ? 'saved' : ''}" data-fav="${l.id}" aria-label="${saved ? 'Remove favorite' : 'Save favorite'}" title="${saved ? 'Saved' : 'Save'}">
        ${saved ? '★' : '☆'}
      </button>
    </div>
    <div class="listing-body">
      <div class="listing-kicker ${isFree ? 'free' : ''}">${esc(cat?.name || 'Resource')} · ${isFree ? 'Free share' : 'Rental'}</div>
      <h3 class="listing-title">${esc(l.itemName)}</h3>
      <div class="listing-loc">${esc(l.approxLocation)}</div>
      <div class="listing-foot">
        <span class="price ${isFree ? 'free' : ''}">${esc(primaryPrice(l))}</span>
        <span class="rating-inline">${owner && owner.rating > 0 ? `<span style="color:var(--brass)">★</span> ${owner.rating.toFixed(1)}` : (l.isAvailableNow ? '<span style="color:var(--success)">Available</span>' : 'Booked')}</span>
      </div>
    </div>
  </article>`;
}

function mapWidgetHtml({ approxLabel, exactAddress, lat, lng, peerLat, peerLng, revealExact }) {
  const dist = revealExact && peerLat != null ? haversineKm(lat, lng, peerLat, peerLng) : null;
  const eta = dist != null ? Math.max(5, Math.round((dist / 22) * 60)) : null;
  const isDark = ui.darkMode;
  const bg = isDark ? '#172027' : '#eceae3';
  const grid = isDark ? '#23303a' : '#dcd8ce';
  const road = isDark ? '#2d3c48' : '#ffffff';
  const cx = revealExact && peerLat != null ? 140 : 210;
  return `<div class="map-box">
    <div class="map-canvas">
      <svg viewBox="0 0 420 170" preserveAspectRatio="none" style="width:100%;height:100%;display:block">
        <rect width="420" height="170" fill="${bg}"/>
        ${[52,104,156,208,260,312,364].map((x) => `<line x1="${x}" y1="0" x2="${x}" y2="170" stroke="${grid}" stroke-width="1"/>`).join('')}
        ${[34,68,102,136].map((y) => `<line x1="0" y1="${y}" x2="420" y2="${y}" stroke="${grid}" stroke-width="1"/>`).join('')}
        <line x1="0" y1="112" x2="420" y2="54" stroke="${road}" stroke-width="7"/>
        <line x1="115" y1="0" x2="180" y2="170" stroke="${road}" stroke-width="6"/>
        <line x1="310" y1="0" x2="275" y2="170" stroke="${road}" stroke-width="4.5"/>
        <rect x="30" y="22" width="72" height="54" rx="6" fill="#0e6b5d" opacity="0.12"/>
        ${revealExact ? `
          ${peerLat != null ? `<line x1="${cx}" y1="86" x2="305" y2="66" stroke="#0e6b5d" stroke-width="2.5" stroke-dasharray="8 6"/>
            <circle cx="305" cy="66" r="8" fill="#10151a"/><circle cx="305" cy="66" r="3" fill="#fff"/>` : ''}
          <circle cx="${cx}" cy="86" r="18" fill="#0e6b5d" opacity="0.22"/>
          <circle cx="${cx}" cy="86" r="7.5" fill="#0e6b5d"/><circle cx="${cx}" cy="86" r="3" fill="#fff"/>
        ` : `
          <circle cx="${cx}" cy="86" r="48" fill="#0e6b5d" opacity="0.14" stroke="#0e6b5d" stroke-width="2" stroke-dasharray="7 5"/>
          <circle cx="${cx}" cy="86" r="6" fill="#0e6b5d"/>
        `}
      </svg>
      <div class="map-coord">${revealExact ? `${lat.toFixed(4)}° N, ${lng.toFixed(4)}° E` : 'Approximate zone · ~600m privacy radius'}</div>
    </div>
    <div style="padding:11px 14px">
      <div style="font-weight:600;font-size:13px">${esc(revealExact && exactAddress ? exactAddress : approxLabel)}</div>
      <div style="font-size:12px;color:var(--ink-muted);margin-top:2px">
        ${revealExact
          ? (dist != null ? `Exact handover unlocked · Est. ${dist} km (~${eta} min city travel)` : 'Exact handover address visible only to booking participants.')
          : 'Exact street address unlocks privately only after booking confirmation.'}
      </div>
    </div>
  </div>`;
}

// ── Header & Footer ─────────────────────────────────────────────────────────────────────────────

function headerHtml() {
  const user = ui.data.currentUser;
  const unreadNotif = ui.data.notifications.filter((n) => !n.isRead).length;
  const unreadMsg = user ? ui.data.messages.filter((m) => m.receiverId === user.id && !m.isRead).length : 0;
  const banner = setting('announcement_banner');
  const r = ui.route.name;
  return `
    ${banner && r === 'home' ? `<div class="announce-bar">${esc(banner)}</div>` : ''}
    <header class="site-header">
      <div class="header-inner">
        <a href="#home" class="brand" data-go="home">${brandLogoHtml(28)}<span>SHARESPACE</span></a>
        <nav class="nav-links" aria-label="Primary">
          <button class="nav-link ${r === 'discover' ? 'active' : ''}" data-go="discover">Discover</button>
          <button class="nav-link ${r === 'categories' ? 'active' : ''}" data-go="categories">Categories</button>
          <button class="nav-link ${r === 'how' ? 'active' : ''}" data-go="how">How It Works</button>
          <button class="nav-link ${r === 'safety' ? 'active' : ''}" data-go="safety">Safety</button>
          <button class="nav-link ${r === 'help' ? 'active' : ''}" data-go="help">Help</button>
          ${user ? `<button class="nav-link ${r === 'bookings' || r === 'booking-detail' || r === 'negotiation' ? 'active' : ''}" data-go="bookings">Bookings</button>` : ''}
        </nav>
        <div class="header-actions">
          <button class="icon-btn" id="toggle-theme" title="Toggle theme" aria-label="Toggle theme">${ui.darkMode ? '☀' : '☾'}</button>
          ${user ? `
            <button class="icon-btn" data-go="chat" title="Messages" aria-label="Messages">✉${unreadMsg ? `<span class="badge-count">${unreadMsg}</span>` : ''}</button>
            <button class="icon-btn" data-go="notifications" title="Notifications" aria-label="Notifications">●${unreadNotif ? `<span class="badge-count">${unreadNotif}</span>` : ''}</button>
            <button class="btn btn-sm btn-accent" data-go="list-form">+ List item</button>
            ${isAdmin() ? `<button class="btn btn-sm btn-primary" data-go="admin">Admin</button>` : ''}
            <button class="btn btn-sm btn-outline" data-go="dashboard">${esc(user.name.split(' ')[0])}</button>
          ` : `
            <button class="btn btn-sm btn-outline" data-go="list-form">List item</button>
            <button class="btn btn-sm btn-primary" data-go="auth" data-mode="LOGIN">Sign in</button>
          `}
        </div>
      </div>
    </header>`;
}

function footerHtml() {
  const claimed = ui.data.superAdminClaimed;
  return `<footer class="site-footer">
    <div class="footer-inner">
      <div>
        <div class="brand">${brandLogoHtml(30)}<span>SHARESPACE</span></div>
        <p style="color:var(--ink-muted);font-size:13px;max-width:300px;margin:10px 0">
          ${esc(setting('tagline', 'Access more. Own less.'))} Hyperlocal resource-sharing & rental marketplace launching in ${esc(setting('launch_city', 'Pune'))} (${esc(setting('currency', 'INR (₹)'))}).
        </p>
        ${ui.data.apkAvailable ? `<a class="link-action" href="/download/sharespace-debug.apk">Download Android APK (debug) →</a>` : ''}
      </div>
      <div>
        <div style="font-weight:600;font-size:12px;text-transform:uppercase;letter-spacing:0.06em">Marketplace</div>
        <div class="footer-links">
          <button data-go="discover">Discover listings</button>
          <button data-go="discover-free">Free community shares</button>
          <button data-go="categories">All 12 categories</button>
          <button data-go="list-form">List a resource</button>
        </div>
      </div>
      <div>
        <div style="font-weight:600;font-size:12px;text-transform:uppercase;letter-spacing:0.06em">Trust & Support</div>
        <div class="footer-links">
          <button data-go="how">How it works</button>
          <button data-go="safety">Safety & handover rules</button>
          <button data-go="help">FAQ & guides</button>
          <button data-go="about">About SHARESPACE</button>
        </div>
      </div>
      <div>
        <div style="font-weight:600;font-size:12px;text-transform:uppercase;letter-spacing:0.06em">Administration</div>
        <div class="footer-links">
          ${!claimed
            ? `<button data-go="auth" data-mode="CLAIM_ADMIN" style="color:var(--accent);font-weight:600">Owner setup (claim Super Admin)</button>`
            : `<button data-go="admin">Admin Control Center</button>`}
          <span style="font-size:12px;color:var(--ink-muted)">No online card collection at launch · Direct UPI/cash logged transparently</span>
        </div>
      </div>
    </div>
  </footer>`;
}

// ── Screens ─────────────────────────────────────────────────────────────────────────────────────

function renderHome() {
  const active = ui.data.listings.filter((l) => l.status === 'ACTIVE');
  const featured = active.filter((l) => l.isFeatured).slice(0, 6);
  const heroObj = HERO_OBJECTS[ui.heroIdx] || HERO_OBJECTS[0];
  const heroListing = listingById(heroObj.listingId);
  const stats = ui.data.publicStats;
  const estCo2 = stats.completedRentals * 14 + stats.activeListings * 3;
  const faqs = ui.data.faqs.filter((f) => f.isPublished).slice(0, 5);

  return `
    <main class="container">
      <section class="hero-grid">
        <div>
          <p class="hero-kicker">${esc(setting('launch_city', 'Pune'))} · Free Sharing & Paid Rentals</p>
          <h1 class="hero-h1">Access more.<br/>Own less.</h1>
          <p class="hero-lead">
            Borrow cameras, laptops, power tools, instruments, books, and camping gear from trusted neighbors—free or at flexible hourly, daily, weekly, and monthly INR rates.
          </p>
          <div class="hero-cta-row">
            <button class="btn btn-lg btn-primary" data-go="discover">Explore nearby</button>
            <button class="btn btn-lg btn-accent" data-go="list-form">List a resource</button>
            <button class="btn btn-lg btn-outline" data-go="discover-free">Free shares</button>
          </div>
          <div class="hero-meta tnum">
            <span><strong>${stats.activeListings}</strong> active listings</span>
            <span>·</span>
            <span><strong>${stats.categoriesCount}</strong> categories</span>
            <span>·</span>
            <span><strong>₹0</strong> launch platform fee</span>
            <span>·</span>
            <span>Dual-party handover checklists</span>
          </div>
        </div>

        <div class="stage-wrap">
          <div class="stage-top">
            <span class="mono">INTERACTIVE 3D SHOWCASE · 0${ui.heroIdx + 1}/0${HERO_OBJECTS.length}</span>
            <button class="stage-toggle" id="toggle-3d">${ui.static3D ? '3D stage' : 'Static 2D'}</button>
          </div>
          <div class="stage-viewport" id="hero-stage">
            <div class="stage-card-3d ${!ui.static3D && !ui.reducedMotion ? 'breathing' : ''}" id="hero-card"
              style="${ui.static3D ? 'transform:none;animation:none' : `transform:rotateX(${ui.heroTiltX}deg) rotateY(${ui.heroTiltY}deg)`}">
              ${mediaHtml(heroObj.key, heroObj.title)}
            </div>
          </div>
          <div class="stage-caption">
            <div>
              <div style="font-size:11px;color:#8fa0b0">${esc(heroObj.tag)}</div>
              <div style="font-weight:600;font-size:14.5px">${esc(heroListing?.itemName || heroObj.title)}</div>
            </div>
            <div style="text-align:right">
              <div class="tnum" style="font-weight:700;color:#4fd1bc">${esc(heroListing ? primaryPrice(heroListing) : '—')}</div>
              ${heroListing ? `<button class="link-action" style="color:#dbe4ec;font-size:11.5px" data-open-item="${heroListing.id}">View item →</button>` : ''}
            </div>
          </div>
          <div class="stage-rail">
            ${HERO_OBJECTS.map((o, idx) => `<button class="stage-chip ${idx === ui.heroIdx ? 'active' : ''}" data-hero-idx="${idx}">${esc(o.title)}</button>`).join('')}
          </div>
        </div>
      </section>

      <section class="section">
        <div class="section-head">
          <div>
            <h2 class="section-title serif">Featured around ${esc(setting('launch_city', 'Pune'))}</h2>
            <p class="section-sub">Studio-inspected community listings ready for pickup or owner delivery.</p>
          </div>
          <button class="link-action" data-go="discover">Browse all ${active.length} →</button>
        </div>
        <div class="grid-3">${featured.map(listingCardHtml).join('')}</div>
      </section>

      <section class="section">
        <div class="section-head">
          <div>
            <h2 class="section-title serif">Popular categories</h2>
            <p class="section-sub">Twelve everyday categories spanning tools, photography, tech, and books.</p>
          </div>
          <button class="link-action" data-go="categories">View all 12 →</button>
        </div>
        <div class="grid-4">
          ${ui.data.categories.filter((c) => c.isActive).slice(0, 8).map((c) => {
            const count = active.filter((l) => l.categoryId === c.id).length;
            return `<div class="card" style="cursor:pointer" data-cat-open="${c.id}">
              <div style="font-weight:600;font-size:14.5px">${esc(c.name)}</div>
              <div style="font-size:12px;color:var(--ink-muted);margin-top:4px">${esc(c.subcategoriesCsv.split(',').slice(0, 3).join(' · '))}</div>
              <div class="mono" style="font-size:11.5px;color:var(--accent);margin-top:10px">${count} active</div>
            </div>`;
          }).join('')}
        </div>
      </section>

      <section class="section">
        <div class="section-head">
          <div>
            <h2 class="section-title serif">Built for both sides of the street</h2>
            <p class="section-sub">Structured agreements, private locations, and clear checklists.</p>
          </div>
          <div class="segmented" style="max-width:280px">
            <button class="seg-btn ${ui.benefitTab === 0 ? 'active' : ''}" data-ben-tab="0">For Borrowers</button>
            <button class="seg-btn ${ui.benefitTab === 1 ? 'active' : ''}" data-ben-tab="1">For Owners</button>
          </div>
        </div>
        <div class="grid-3">
          ${(ui.benefitTab === 0 ? [
            ['Flexible durations', 'Choose hourly, daily, weekly, or monthly windows with transparent INR totals and zero hidden checkout fees.'],
            ['Smart Offer negotiation', 'Propose adjusted pricing, pickup/return locations, or dates formally—chat never traps you into a booking.'],
            ['Verified handovers', 'Inspect power, accessories, and exterior condition together at pickup and return with timestamped confirmation.'],
          ] : [
            ['Earn or share free', 'Offset ownership costs on cameras, drills, and laptops—or share books and sports gear free with neighbors.'],
            ['Private street addresses', 'Public listings show only an approximate ~600m zone. Exact address unlocks only after you confirm a booking.'],
            ['Overlap protection', 'Confirmed and active bookings automatically block conflicting date/hour requests in the database.'],
          ]).map(([t, d]) => `<div class="card"><div style="font-weight:600;font-size:15px">${t}</div><p style="margin:6px 0 0;color:var(--ink-muted);font-size:13px">${d}</p></div>`).join('')}
        </div>
      </section>

      <section class="section">
        <div class="card-subtle">
          <div class="section-head" style="margin-bottom:14px">
            <div>
              <h2 class="section-title" style="font-size:22px">Live community impact</h2>
              <p class="section-sub">Real counts from the local database (CO₂e figure is a labeled illustrative estimate).</p>
            </div>
          </div>
          <div class="grid-4">
            <div class="card"><div class="kpi-val">${stats.activeListings}</div><div class="kpi-label">Active shared resources</div></div>
            <div class="card"><div class="kpi-val">${stats.freeListings}</div><div class="kpi-label">Free community items</div></div>
            <div class="card"><div class="kpi-val">${stats.completedRentals}</div><div class="kpi-label">Completed rentals</div></div>
            <div class="card"><div class="kpi-val">~${estCo2} kg</div><div class="kpi-label">Est. CO₂e saved (indicative)</div></div>
          </div>
        </div>
      </section>

      <section class="section">
        <div class="section-head">
          <div>
            <h2 class="section-title serif">Common questions</h2>
          </div>
          <button class="link-action" data-go="help">Full Help Center →</button>
        </div>
        <div style="display:flex;flex-direction:column;gap:8px">
          ${faqs.map((f) => {
            const open = ui.faqExpanded === f.id;
            return `<div class="acc-item" data-faq="${f.id}">
              <div class="row-between">
                <span style="font-weight:600">${esc(f.question)}</span>
                <span style="color:var(--ink-muted)">${open ? '−' : '+'}</span>
              </div>
              ${open ? `<p style="margin:10px 0 0;color:var(--ink-secondary);font-size:13px">${esc(f.answer)}</p>` : ''}
            </div>`;
          }).join('')}
        </div>
      </section>
    </main>`;
}

function renderDiscover() {
  const active = ui.data.listings.filter((l) => l.status === 'ACTIVE');
  const filtered = active.filter((l) => {
    if (ui.catId && l.categoryId !== ui.catId) return false;
    if (ui.freeOnly && l.sharingType !== 'FREE') return false;
    if (ui.availOnly && !l.isAvailableNow) return false;
    if (ui.conditionFilter && l.condition !== ui.conditionFilter) return false;
    if (ui.areaFilter && !l.approxLocation.toLowerCase().includes(ui.areaFilter.toLowerCase())) return false;
    if (ui.unitFilter && !supportedUnits(l).includes(ui.unitFilter)) return false;
    if (l.sharingType === 'PAID' && l.priceDaily > 0 && l.priceDaily > ui.maxPrice) return false;
    if (ui.q.trim()) {
      const hay = `${l.itemName} ${l.description} ${l.brand} ${l.approxLocation} ${l.subcategory} ${catById(l.categoryId)?.name || ''}`.toLowerCase();
      if (!hay.includes(ui.q.trim().toLowerCase())) return false;
    }
    return true;
  }).sort((a, b) => {
    if (ui.sortBy === 'price_asc') return (a.priceDaily || 0) - (b.priceDaily || 0);
    if (ui.sortBy === 'price_desc') return (b.priceDaily || 0) - (a.priceDaily || 0);
    if (ui.sortBy === 'newest') return b.createdAt - a.createdAt;
    return (b.isFeatured ? 1000 : 0) + b.viewCount - ((a.isFeatured ? 1000 : 0) + a.viewCount);
  });

  const recent = ui.data.recentlyViewedIds.map(listingById).filter((x) => x && x.status === 'ACTIVE').slice(0, 4);

  return `<main class="container">
    <div class="section-head">
      <div>
        <h1 class="section-title serif">Discover resources</h1>
        <p class="section-sub tnum">${filtered.length} of ${active.length} active listing(s) in ${esc(setting('launch_city', 'Pune'))}</p>
      </div>
      <div class="row">
        <button class="btn btn-sm btn-outline" id="toggle-discover-map">${ui.showMap ? 'Hide map' : 'Map preview'}</button>
        <select class="select" id="sort-select" style="width:auto;height:34px;padding:0 10px;font-size:12.5px">
          <option value="featured" ${ui.sortBy === 'featured' ? 'selected' : ''}>Sort: Featured</option>
          <option value="price_asc" ${ui.sortBy === 'price_asc' ? 'selected' : ''}>Price: Low to high</option>
          <option value="price_desc" ${ui.sortBy === 'price_desc' ? 'selected' : ''}>Price: High to low</option>
          <option value="newest" ${ui.sortBy === 'newest' ? 'selected' : ''}>Newest first</option>
        </select>
      </div>
    </div>

    <div class="card" style="margin-bottom:16px">
      <div class="row row-wrap">
        <input class="input" id="discover-search" value="${esc(ui.q)}" placeholder="Try: camera under ₹1500 near Koregaon Park, or free books..." style="flex:1;min-width:220px" />
        <button class="btn btn-accent" id="smart-search-btn">Smart parse</button>
        <button class="btn btn-outline" id="reset-filters">Reset</button>
      </div>
      ${ui.smartExplain ? `<div style="margin-top:8px;font-size:12px;color:var(--accent)">${esc(ui.smartExplain)}</div>` : ''}
      <div class="chip-row" style="margin-top:12px">
        <button class="chip ${!ui.catId ? 'active' : ''}" data-filter-cat="">All</button>
        <button class="chip accent ${ui.freeOnly ? 'active' : ''}" id="toggle-free">Free only</button>
        <button class="chip accent ${ui.availOnly ? 'active' : ''}" id="toggle-avail">Available now</button>
        ${ui.data.categories.filter((c) => c.isActive).map((c) => `<button class="chip ${ui.catId === c.id ? 'active' : ''}" data-filter-cat="${c.id}">${esc(c.name)}</button>`).join('')}
      </div>
      <div class="row row-wrap" style="margin-top:10px;font-size:12.5px">
        <select class="select" id="filter-unit" style="width:auto;height:32px;padding:0 10px;font-size:12px">
          <option value="">Any duration</option>
          ${Object.entries(UNIT_META).map(([k, v]) => `<option value="${k}" ${ui.unitFilter === k ? 'selected' : ''}>${v.label}</option>`).join('')}
        </select>
        <select class="select" id="filter-cond" style="width:auto;height:32px;padding:0 10px;font-size:12px">
          <option value="">Any condition</option>
          ${Object.entries(CONDITION_LABELS).map(([k, v]) => `<option value="${k}" ${ui.conditionFilter === k ? 'selected' : ''}>${v}</option>`).join('')}
        </select>
        <input class="input" id="filter-area" value="${esc(ui.areaFilter)}" placeholder="Neighborhood (e.g. Baner)" style="width:180px;height:32px;font-size:12px" />
        <label class="row" style="gap:6px;color:var(--ink-muted);font-size:12px">
          Max daily: <strong class="tnum" style="color:var(--ink)">${inr(ui.maxPrice)}</strong>
          <input type="range" id="filter-max" min="200" max="20000" step="100" value="${ui.maxPrice}" />
        </label>
      </div>
    </div>

    ${ui.showMap ? `<div style="margin-bottom:20px">${mapWidgetHtml({ approxLabel: `${filtered.length} approximate neighborhood zones in ${setting('launch_city', 'Pune')}`, exactAddress: null, lat: 18.5204, lng: 73.8567, revealExact: false })}</div>` : ''}

    ${filtered.length === 0 ? `<div class="card-subtle" style="text-align:center;padding:42px 20px">
      <h3 style="margin:0">No matching resources</h3>
      <p style="color:var(--ink-muted)">Try broadening your neighborhood, price cap, or category filter.</p>
      <button class="btn btn-outline" id="reset-filters-empty">Clear all filters</button>
    </div>` : `<div class="grid-3">${filtered.map(listingCardHtml).join('')}</div>`}

    ${recent.length ? `<section class="section">
      <div class="section-head"><h2 class="section-title" style="font-size:22px">Recently viewed</h2></div>
      <div class="grid-4">${recent.map(listingCardHtml).join('')}</div>
    </section>` : ''}
  </main>`;
}

function renderItemDetail(id) {
  const l = listingById(id);
  if (!l) return `<main class="container"><div class="card-subtle">Listing not found. <button class="link-action" data-go="discover">Back to Discover</button></div></main>`;
  const owner = userById(l.ownerId);
  const cat = catById(l.categoryId);
  const units = supportedUnits(l);
  if (!units.includes(ui.detailUnit)) ui.detailUnit = units[0];
  const isFree = l.sharingType === 'FREE';
  const rate = priceFor(l, ui.detailUnit);
  const rentalSub = isFree ? 0 : rate * ui.detailQty;
  const delFee = ui.detailDelivery === 'OWNER_DELIVERY' && l.deliveryAvailable ? l.deliveryCharge : 0;
  const total = rentalSub + delFee + l.securityDeposit;
  const startMs = computeStartMillis(ui.detailDayOffset, ui.detailUnit === 'HOURLY' ? ui.detailHour : 10);
  const endMs = startMs + ui.detailQty * UNIT_META[ui.detailUnit].ms;
  const saved = ui.data.favoriteIds.includes(l.id);
  const isOwn = ui.data.currentUser?.id === l.ownerId;
  const reviews = ui.data.reviews.filter((r) => r.listingId === l.id);
  const related = ui.data.listings.filter((x) => x.status === 'ACTIVE' && x.id !== l.id && x.categoryId === l.categoryId).slice(0, 3);

  return `<main class="container">
    <div style="margin-bottom:14px"><button class="btn btn-sm btn-ghost" data-go="discover">← Back to Discover</button></div>
    <div class="detail-grid">
      <div style="display:flex;flex-direction:column;gap:18px">
        <div style="border-radius:var(--radius-lg);overflow:hidden;border:1px solid var(--border-subtle);aspect-ratio:4/3;background:#e5e1d8">
          ${mediaHtml(l.imageKey, l.itemName)}
        </div>
        <div>
          <div class="listing-kicker ${isFree ? 'free' : ''}" style="font-size:12.5px">
            ${esc(cat?.name || 'Resource')} · ${esc(l.subcategory)} · ${esc(CONDITION_LABELS[l.condition] || l.condition)} · ${l.viewCount} views
          </div>
          <h1 class="section-title serif" style="margin-top:6px">${esc(l.itemName)}</h1>
          <div style="color:var(--ink-muted);margin-top:4px">${esc(l.brand ? `${l.brand} · ` : '')}${esc(l.approxLocation)}, ${esc(l.city)}</div>
        </div>

        <div class="card">
          <h3 style="margin:0 0 8px;font-size:15px">About this item</h3>
          <p style="margin:0;color:var(--ink-secondary)">${esc(l.description)}</p>
          ${l.usageRules ? `<hr class="divider"/><div style="font-size:12px;font-weight:600;color:var(--ink-muted)">Usage rules</div><p style="margin:4px 0 0;color:var(--ink-secondary);font-size:13px">${esc(l.usageRules)}</p>` : ''}
          ${l.additionalInstructions ? `<div style="font-size:12px;font-weight:600;color:var(--ink-muted);margin-top:10px">Handover instructions</div><p style="margin:4px 0 0;color:var(--ink-secondary);font-size:13px">${esc(l.additionalInstructions)}</p>` : ''}
        </div>

        ${mapWidgetHtml({ approxLabel: `${l.approxLocation}, ${l.city}`, exactAddress: l.exactPickupAddress, lat: l.latitude, lng: l.longitude, revealExact: isOwn || isAdmin() })}

        <div class="card">
          <div class="row-between">
            <div class="row" style="cursor:pointer" data-open-profile="${l.ownerId}">
              <div class="avatar">${esc(owner?.avatarInitials || 'M')}</div>
              <div>
                <div style="font-weight:600">${esc(owner?.name || 'Member')}</div>
                <div style="font-size:12px;color:var(--ink-muted)">${esc(owner?.approxLocation || '')} · ${owner?.reviewCount ? `★ ${owner.rating.toFixed(1)} (${owner.reviewCount})` : 'No reviews yet'} · ${owner?.completedRentals || 0} completed</div>
                <div style="font-size:11.5px;color:${owner?.emailVerified ? 'var(--success)' : 'var(--ink-muted)'}">${owner?.emailVerified ? 'Email verified (local)' : 'Email unverified'} · ID KYC not active</div>
              </div>
            </div>
            ${!isOwn ? `<button class="btn btn-sm btn-outline" id="msg-owner-btn" data-peer="${l.ownerId}" data-lid="${l.id}">Message</button>` : ''}
          </div>
        </div>

        <div class="card">
          <div class="row-between" style="margin-bottom:10px">
            <h3 style="margin:0;font-size:15px">Transaction-linked reviews (${reviews.length})</h3>
            ${!isOwn ? `<button class="link-action" style="color:var(--danger);font-size:12px" id="report-listing-btn" data-lid="${l.id}">Report listing</button>` : ''}
          </div>
          ${reviews.length === 0 ? `<p style="margin:0;color:var(--ink-muted);font-size:13px">No reviews yet. Reviews unlock strictly after completed bookings.</p>` : reviews.map((r) => `
            <div style="padding:10px 0;border-top:1px solid var(--border-subtle)">
              <div class="row-between"><strong>${esc(r.reviewerName)}</strong><span class="tnum"><span style="color:var(--brass)">★</span> ${r.rating}.0</span></div>
              <p style="margin:4px 0 2px;font-size:13px;color:var(--ink-secondary)">${esc(r.comment)}</p>
              <div style="font-size:11px;color:var(--ink-muted)">${fmtDateFull(r.createdAt)}</div>
            </div>`).join('')}
        </div>
      </div>

      <aside class="card sticky-panel">
        <div class="row-between" style="margin-bottom:12px">
          <div>
            <div class="price ${isFree ? 'free' : ''}" style="font-size:24px">${esc(isFree ? 'Free Share' : `${inr(rate)} / ${UNIT_META[ui.detailUnit].short}`)}</div>
            <div style="font-size:12px;color:var(--ink-muted)">${l.securityDeposit ? `Refundable deposit ${inr(l.securityDeposit)}` : 'No deposit required'}</div>
          </div>
          <button class="btn btn-sm btn-outline" data-fav="${l.id}">${saved ? '★ Saved' : '☆ Save'}</button>
        </div>

        <div class="field">
          <label>Duration unit</label>
          <div class="chip-row wrap">
            ${units.map((u) => `<button class="chip ${ui.detailUnit === u ? 'active' : ''}" data-d-unit="${u}">${UNIT_META[u].label}${!isFree ? ` (${inr(priceFor(l, u))})` : ''}</button>`).join('')}
          </div>
        </div>

        <div class="row-between" style="margin-bottom:12px">
          <span style="font-size:12.5px;font-weight:600;color:var(--ink-secondary)">Quantity (${UNIT_META[ui.detailUnit].short}s)</span>
          <div class="row" style="gap:8px">
            <button class="btn btn-sm btn-outline" id="qty-minus">−</button>
            <strong class="tnum" style="min-width:24px;text-align:center">${ui.detailQty}</strong>
            <button class="btn btn-sm btn-outline" id="qty-plus">+</button>
          </div>
        </div>

        <div class="field">
          <label>Start date</label>
          <div class="chip-row wrap">
            ${[[1,'Tomorrow'],[2,'+2 days'],[4,'+4 days'],[7,'+1 week'],[14,'+2 weeks']].map(([d, lbl]) => `<button class="chip ${ui.detailDayOffset === d ? 'active' : ''}" data-d-day="${d}">${lbl}</button>`).join('')}
          </div>
        </div>

        ${ui.detailUnit === 'HOURLY' ? `<div class="field">
          <label>Start hour</label>
          <div class="chip-row wrap">
            ${[8,9,10,12,14,16,18,20].map((h) => `<button class="chip ${ui.detailHour === h ? 'active' : ''}" data-d-hour="${h}">${h > 12 ? h - 12 : h} ${h >= 12 ? 'PM' : 'AM'}</button>`).join('')}
          </div>
        </div>` : ''}

        <div class="field">
          <label>Handover mode</label>
          <select class="select" id="detail-delivery">
            <option value="SELF_PICKUP" ${ui.detailDelivery === 'SELF_PICKUP' ? 'selected' : ''}>Self Pickup (₹0)</option>
            ${l.deliveryAvailable ? `<option value="OWNER_DELIVERY" ${ui.detailDelivery === 'OWNER_DELIVERY' ? 'selected' : ''}>Owner Delivery (${inr(l.deliveryCharge)})</option>` : ''}
            <option value="ALT_PICKUP" ${ui.detailDelivery === 'ALT_PICKUP' ? 'selected' : ''}>Alternate Pickup Point</option>
          </select>
        </div>

        <div id="conflict-indicator" class="notice ${ui.detailConflict ? 'notice-danger' : 'notice-success'}" style="margin-bottom:12px">
          ${ui.detailConflict ? 'Conflict detected: overlaps an already confirmed or active booking.' : 'Selected window is available (no confirmed overlap).'}
        </div>

        <div style="font-size:12px;color:var(--ink-muted);margin-bottom:8px">${fmtDateTime(startMs)} → ${fmtDateTime(endMs)}</div>
        <div class="kv"><span>Rental subtotal</span><strong class="tnum">${isFree ? '₹0' : inr(rentalSub)}</strong></div>
        <div class="kv"><span>Delivery fee</span><strong class="tnum">${inr(delFee)}</strong></div>
        <div class="kv"><span>Refundable deposit</span><strong class="tnum">${inr(l.securityDeposit)}</strong></div>
        <hr class="divider"/>
        <div class="kv" style="font-size:15px"><span style="color:var(--ink);font-weight:600">Total agreed</span><strong class="tnum">${isFree && !l.securityDeposit ? 'Free' : inr(total)}</strong></div>

        <div style="margin-top:14px;display:flex;flex-direction:column;gap:8px">
          ${isOwn
            ? `<button class="btn btn-primary btn-full" data-edit-listing="${l.id}">Edit my listing</button>`
            : `<button class="btn btn-accent btn-lg btn-full" id="open-request-modal" ${ui.detailConflict ? 'disabled' : ''}>${isFree ? 'Request Free Share' : 'Request / Make Smart Offer'}</button>`}
        </div>
        <p style="margin:10px 0 0;font-size:11.5px;color:var(--ink-muted)">
          No online payment is charged. Settle agreed INR directly via UPI or cash after the owner confirms.
        </p>
      </aside>
    </div>

    ${related.length ? `<section class="section"><h2 class="section-title" style="font-size:22px;margin-bottom:16px">More in ${esc(cat?.name || 'category')}</h2><div class="grid-3">${related.map(listingCardHtml).join('')}</div></section>` : ''}
  </main>`;
}

function renderListingForm(editingId) {
  const ex = editingId ? listingById(editingId) : null;
  const cats = ui.data.categories.filter((c) => c.isActive);
  const defCat = ex ? catById(ex.categoryId) : cats[0];
  return `<main class="container" style="max-width:780px">
    <h1 class="section-title serif">${ex ? 'Edit listing' : 'List a resource'}</h1>
    <p class="section-sub" style="margin-bottom:18px">Share idle belongings free or set independent INR hourly, daily, weekly, and monthly rates.</p>

    <div class="card-accent" style="margin-bottom:16px">
      <div style="font-weight:600;font-size:13px;color:var(--accent);margin-bottom:8px">Smart listing helper (local catalog data)</div>
      <div class="row row-wrap" style="gap:8px">
        <button type="button" class="btn btn-sm btn-outline" id="ai-suggest-cat">Suggest category</button>
        <button type="button" class="btn btn-sm btn-outline" id="ai-draft-desc">Draft description</button>
        <button type="button" class="btn btn-sm btn-outline" id="ai-rec-price">Recommend INR rates</button>
      </div>
      <div id="lf-hint" style="font-size:12px;color:var(--ink-secondary);margin-top:8px"></div>
    </div>

    <form id="listing-form" class="card">
      <input type="hidden" name="id" value="${ex?.id || 0}" />
      <input type="hidden" name="imageKey" id="lf-img-key" value="${esc(ex?.imageKey || 'photo_dslr')}" />

      <div class="field">
        <label>Photograph (upload from device or pick studio reference)</label>
        <div class="row row-wrap">
          <div id="lf-preview" style="width:120px;height:90px;border-radius:6px;overflow:hidden;border:1px solid var(--border)">${mediaHtml(ex?.imageKey || 'photo_dslr', 'Preview')}</div>
          <div>
            <input type="file" id="lf-file" accept="image/*" style="font-size:12px" />
            <div class="chip-row wrap" style="margin-top:8px">
              ${MEDIA_PRESETS.map(([k, lbl]) => `<button type="button" class="chip ${(ex?.imageKey || 'photo_dslr') === k ? 'active' : ''}" data-preset="${k}">${lbl}</button>`).join('')}
            </div>
          </div>
        </div>
      </div>

      <div class="grid-2">
        <div class="field"><label>Item name *</label><input class="input" name="itemName" id="lf-name" required value="${esc(ex?.itemName || '')}" placeholder="e.g. Sony A7 III + 50mm Lens" /></div>
        <div class="field"><label>Brand / model</label><input class="input" name="brand" id="lf-brand" value="${esc(ex?.brand || '')}" /></div>
      </div>
      <div class="field"><label>Description *</label><textarea class="textarea" name="description" id="lf-desc" required placeholder="Included accessories, condition details, ideal use cases...">${esc(ex?.description || '')}</textarea></div>
      <div class="grid-3">
        <div class="field"><label>Category</label>
          <select class="select" name="categoryId" id="lf-cat">
            ${cats.map((c) => `<option value="${c.id}" ${c.id === (defCat?.id || 1) ? 'selected' : ''}>${esc(c.name)}</option>`).join('')}
          </select>
        </div>
        <div class="field"><label>Subcategory</label><input class="input" name="subcategory" id="lf-sub" value="${esc(ex?.subcategory || defCat?.subcategoriesCsv.split(',')[0].trim() || 'General')}" /></div>
        <div class="field"><label>Condition</label>
          <select class="select" name="condition" id="lf-cond">
            ${Object.entries(CONDITION_LABELS).map(([k, v]) => `<option value="${k}" ${(ex?.condition || 'EXCELLENT') === k ? 'selected' : ''}>${v}</option>`).join('')}
          </select>
        </div>
      </div>

      <hr class="divider"/>
      <div class="field"><label>Sharing mode</label>
        <select class="select" name="sharingType" id="lf-mode">
          <option value="PAID" ${(ex?.sharingType || 'PAID') === 'PAID' ? 'selected' : ''}>Paid Rental (INR ₹)</option>
          <option value="FREE" ${ex?.sharingType === 'FREE' ? 'selected' : ''}>Free Sharing</option>
        </select>
      </div>
      <div class="grid-2" id="lf-rates">
        <div class="field"><label><input type="checkbox" name="supportsHourly" ${ex?.supportsHourly ? 'checked' : ''}/> Hourly rate (₹)</label><input class="input" type="number" min="0" name="priceHourly" id="lf-ph" value="${ex?.priceHourly || ''}" placeholder="0"/></div>
        <div class="field"><label><input type="checkbox" name="supportsDaily" ${ex ? (ex.supportsDaily ? 'checked' : '') : 'checked'}/> Daily rate (₹)</label><input class="input" type="number" min="0" name="priceDaily" id="lf-pd" value="${ex?.priceDaily || ''}" placeholder="0"/></div>
        <div class="field"><label><input type="checkbox" name="supportsWeekly" ${ex ? (ex.supportsWeekly ? 'checked' : '') : 'checked'}/> Weekly rate (₹)</label><input class="input" type="number" min="0" name="priceWeekly" id="lf-pw" value="${ex?.priceWeekly || ''}" placeholder="0"/></div>
        <div class="field"><label><input type="checkbox" name="supportsMonthly" ${ex?.supportsMonthly ? 'checked' : ''}/> Monthly rate (₹)</label><input class="input" type="number" min="0" name="priceMonthly" id="lf-pm" value="${ex?.priceMonthly || ''}" placeholder="0"/></div>
      </div>
      <div class="field"><label>Refundable security deposit (₹, optional)</label><input class="input" type="number" min="0" name="securityDeposit" id="lf-dep" value="${ex?.securityDeposit || ''}" placeholder="0"/></div>

      <hr class="divider"/>
      <div class="grid-2">
        <div class="field"><label>City</label><input class="input" name="city" value="${esc(ex?.city || ui.data.currentUser?.city || 'Pune')}"/></div>
        <div class="field"><label>Approximate neighborhood *</label><input class="input" name="approxLocation" required value="${esc(ex?.approxLocation || ui.data.currentUser?.approxLocation || 'Koregaon Park')}"/></div>
      </div>
      <div class="grid-2">
        <div class="field"><label>Exact pickup address (private until confirmed)</label><input class="input" name="exactPickupAddress" value="${esc(ex?.exactPickupAddress || '')}"/></div>
        <div class="field"><label>Exact return address (optional)</label><input class="input" name="exactReturnAddress" value="${esc(ex?.exactReturnAddress || '')}"/></div>
      </div>
      <div class="grid-2">
        <div class="field"><label><input type="checkbox" name="deliveryAvailable" ${ex?.deliveryAvailable ? 'checked' : ''}/> Offer owner delivery</label><input class="input" type="number" min="0" name="deliveryCharge" value="${ex?.deliveryCharge || ''}" placeholder="Delivery charge (₹)"/></div>
        <div class="field" style="justify-content:center"><label><input type="checkbox" name="isAvailableNow" ${ex ? (ex.isAvailableNow ? 'checked' : '') : 'checked'}/> Available for immediate requests</label></div>
      </div>
      <div class="field"><label>Usage rules</label><textarea class="textarea" name="usageRules" id="lf-rules">${esc(ex?.usageRules || '')}</textarea></div>
      <div class="field"><label>Additional handover instructions</label><textarea class="textarea" name="additionalInstructions">${esc(ex?.additionalInstructions || '')}</textarea></div>

      <div class="row" style="justify-content:flex-end;margin-top:8px">
        <button type="button" class="btn btn-outline" data-go="dashboard">Cancel</button>
        <button type="submit" class="btn btn-accent">${ex ? 'Save changes' : 'Publish listing'}</button>
      </div>
    </form>
  </main>`;
}

function renderBookings() {
  const uid = ui.data.currentUser.id;
  const mine = ui.data.bookings.filter((b) => b.ownerId === uid || b.borrowerId === uid);
  const pend = new Set(['REQUEST_SUBMITTED', 'AWAITING_OWNER_RESPONSE', 'NEGOTIATING']);
  const hist = new Set(['COMPLETED', 'CANCELLED', 'RETURNED']);
  const list = mine.filter((b) => {
    if (ui.bookingsTab === 0) return b.borrowerId === uid && !hist.has(b.status);
    if (ui.bookingsTab === 1) return b.ownerId === uid && !hist.has(b.status);
    if (ui.bookingsTab === 2) return pend.has(b.status);
    return hist.has(b.status) || b.status === 'DISPUTED';
  });

  return `<main class="container" style="max-width:920px">
    <div class="section-head">
      <div><h1 class="section-title serif">Bookings & Requests</h1><p class="section-sub">Borrowing, lending, structured counteroffers, and handover records.</p></div>
    </div>
    <div class="segmented" style="margin-bottom:18px">
      ${['Borrowing', 'Lending', 'Requests', 'History'].map((lbl, i) => `<button class="seg-btn ${ui.bookingsTab === i ? 'active' : ''}" data-bk-tab="${i}">${lbl}</button>`).join('')}
    </div>
    ${list.length === 0 ? `<div class="card-subtle" style="text-align:center;padding:42px 20px">
      <h3 style="margin:0">No bookings here yet</h3>
      <p style="color:var(--ink-muted)">Explore nearby listings to send a request or make a Smart Offer.</p>
      <button class="btn btn-outline" data-go="discover">Explore Discover</button>
    </div>` : `<div style="display:flex;flex-direction:column;gap:12px">
      ${list.map((b) => {
        const l = listingById(b.listingId);
        const isOwner = b.ownerId === uid;
        const peer = userById(isOwner ? b.borrowerId : b.ownerId);
        const pendOffers = ui.data.offers.filter((o) => o.bookingId === b.id && o.status === 'PENDING').length;
        return `<div class="card" style="cursor:pointer" data-open-booking="${b.id}">
          <div class="row-between row-wrap">
            <div class="row">
              <div style="width:68px;height:52px;border-radius:6px;overflow:hidden;flex-shrink:0">${mediaHtml(l?.imageKey || 'photo_dslr', l?.itemName || '')}</div>
              <div>
                <div class="mono" style="font-size:11.5px;color:var(--ink-muted)">${esc(b.bookingCode)} · ${isOwner ? 'Lending' : 'Borrowing'}</div>
                <div style="font-weight:600;font-size:15px">${esc(l?.itemName || `Listing #${b.listingId}`)}</div>
                <div style="font-size:12px;color:var(--ink-muted)">${fmtDate(b.startMillis)} – ${fmtDate(b.endMillis)} · ${b.quantity} ${UNIT_META[b.rentalUnit]?.short || 'day'} · ${esc(peer?.name || 'Member')}</div>
              </div>
            </div>
            <div style="text-align:right">
              <div class="price ${b.isFreeSharing ? 'free' : ''}">${b.isFreeSharing ? 'Free' : inr(b.totalAgreedAmount)}</div>
              <div class="status-inline ${statusTone(b.status)}">${esc(labelize(b.status))}</div>
              <div style="font-size:11px;color:var(--ink-muted)">${esc(PAYMENT_LABELS[b.paymentStatus] || b.paymentStatus)}</div>
            </div>
          </div>
          ${pendOffers ? `<div class="card-accent" style="margin-top:10px;padding:8px 12px;font-size:12px;font-weight:600;color:var(--accent)" data-open-neg="${b.id}">${pendOffers} active offer awaiting response · Open Negotiation Room →</div>` : ''}
        </div>`;
      }).join('')}
    </div>`}
  </main>`;
}

function renderBookingDetail(id) {
  const b = ui.data.bookings.find((x) => x.id === id);
  if (!b) return `<main class="container"><div class="card-subtle">Booking record not found.</div></main>`;
  const uid = ui.data.currentUser.id;
  const isOwner = b.ownerId === uid;
  const isBorrower = b.borrowerId === uid;
  const isPart = isOwner || isBorrower;
  const l = listingById(b.listingId);
  const owner = userById(b.ownerId);
  const bor = userById(b.borrowerId);
  const peer = isOwner ? bor : owner;
  const stepIdx = LIFECYCLE.indexOf(b.status);
  const pickup = ui.data.handovers.find((h) => h.bookingId === b.id && h.phase === 'PICKUP');
  const ret = ui.data.handovers.find((h) => h.bookingId === b.id && h.phase === 'RETURN');
  const disp = ui.data.disputes.find((d) => d.bookingId === b.id);
  const reviewed = ui.data.reviews.some((r) => r.bookingId === b.id && r.reviewerId === uid);
  const offersCount = ui.data.offers.filter((o) => o.bookingId === b.id).length;

  let actionBtns = '';
  if (isPart && b.status !== 'COMPLETED' && b.status !== 'CANCELLED') {
    if ((b.status === 'REQUEST_SUBMITTED' || b.status === 'AWAITING_OWNER_RESPONSE') && isOwner) {
      actionBtns = `<button class="btn btn-accent" data-bk-advance="${b.id}" data-st="CONFIRMED">Accept & Confirm</button>
        <button class="btn btn-outline" data-open-neg="${b.id}">Counteroffer</button>`;
    } else if (b.status === 'NEGOTIATING') {
      actionBtns = `<button class="btn btn-accent" data-open-neg="${b.id}">Open Negotiation Room</button>`;
    } else if (b.status === 'CONFIRMED' && isOwner) {
      actionBtns = `<button class="btn btn-accent" data-bk-advance="${b.id}" data-st="READY_FOR_PICKUP">Mark Ready for Pickup</button>`;
    } else if (b.status === 'READY_FOR_PICKUP') {
      actionBtns = `<button class="btn btn-accent" data-bk-advance="${b.id}" data-st="PICKED_UP">Confirm Picked Up</button>`;
    } else if (b.status === 'PICKED_UP') {
      actionBtns = `<button class="btn btn-accent" data-bk-advance="${b.id}" data-st="ACTIVE_RENTAL">Start Active Rental</button>`;
    } else if (b.status === 'ACTIVE_RENTAL') {
      actionBtns = `<button class="btn btn-accent" data-bk-advance="${b.id}" data-st="RETURN_PENDING">Mark Return Pending</button>`;
    } else if (b.status === 'RETURN_PENDING' && isOwner) {
      actionBtns = `<button class="btn btn-accent" data-bk-advance="${b.id}" data-st="RETURNED">Confirm Returned</button>`;
    } else if (b.status === 'RETURNED' && isOwner) {
      actionBtns = `<button class="btn btn-accent" data-bk-advance="${b.id}" data-st="COMPLETED">Mark Completed</button>`;
    }
    if (stepIdx >= 0 && stepIdx <= 5) {
      actionBtns += `<button class="btn btn-danger" id="btn-cancel-bk" data-bid="${b.id}">Cancel booking</button>`;
    }
  }

  return `<main class="container" style="max-width:960px">
    <div style="margin-bottom:12px"><button class="btn btn-sm btn-ghost" data-go="bookings">← All bookings</button></div>
    <div class="card" style="margin-bottom:16px">
      <div class="row-between row-wrap">
        <span class="mono" style="font-size:12px;color:var(--ink-muted)">${esc(b.bookingCode)} · Agreement v${b.agreementVersion}</span>
        <span class="status-inline ${statusTone(b.status)}">${esc(labelize(b.status))}</span>
      </div>
      <div class="row row-wrap" style="margin-top:12px">
        <div style="width:84px;height:64px;border-radius:6px;overflow:hidden">${mediaHtml(l?.imageKey || 'photo_dslr', l?.itemName || '')}</div>
        <div style="flex:1">
          <h1 style="margin:0;font-size:21px;cursor:pointer" data-open-item="${b.listingId}">${esc(l?.itemName || '')}</h1>
          <div style="font-size:12.5px;color:var(--ink-muted)">Owner: ${esc(owner?.name || '')} · Borrower: ${esc(bor?.name || '')}</div>
          <div style="font-size:12.5px;color:var(--ink-secondary)">${fmtDateTime(b.startMillis)} → ${fmtDateTime(b.endMillis)}</div>
        </div>
        <div class="row">
          <button class="btn btn-sm btn-outline" data-open-neg="${b.id}">Offers (${offersCount})</button>
          ${isPart && peer ? `<button class="btn btn-sm btn-outline" data-open-chat-bk="${b.id}" data-peer="${peer.id}" data-lid="${b.listingId}">Message</button>` : ''}
        </div>
      </div>
      ${actionBtns ? `<hr class="divider"/><div class="row row-wrap">${actionBtns}</div>` : ''}
      ${b.status === 'COMPLETED' && isPart ? `<hr class="divider"/><div class="row-between">
        <span style="font-size:13px">${reviewed ? 'You submitted a transaction-linked review for this booking.' : `Rate ${esc(peer?.name || 'your peer')} based on this completed booking.`}</span>
        ${!reviewed ? `<button class="btn btn-sm btn-accent" id="btn-review-bk" data-bid="${b.id}">Leave review</button>` : ''}
      </div>` : ''}
    </div>

    <div class="grid-2" style="margin-bottom:16px">
      <div class="card">
        <h3 style="margin:0 0 8px;font-size:15px">Locked agreed terms</h3>
        <div class="kv"><span>Mode</span><strong>${b.isFreeSharing ? 'Free share' : 'Paid rental'}</strong></div>
        <div class="kv"><span>Duration</span><strong class="tnum">${b.quantity} ${UNIT_META[b.rentalUnit]?.label || b.rentalUnit}</strong></div>
        <div class="kv"><span>Delivery</span><strong>${esc(DELIVERY_LABELS[b.deliveryMode] || b.deliveryMode)}</strong></div>
        <div class="kv"><span>Rental fee</span><strong class="tnum">${b.isFreeSharing ? '₹0' : inr(b.agreedRentalPrice)}</strong></div>
        <div class="kv"><span>Delivery charge</span><strong class="tnum">${inr(b.deliveryCharge)}</strong></div>
        <div class="kv"><span>Refundable deposit</span><strong class="tnum">${inr(b.securityDeposit)}</strong></div>
        <hr class="divider"/>
        <div class="kv"><span style="color:var(--ink);font-weight:600">Total agreed</span><strong class="price">${b.isFreeSharing && !b.securityDeposit ? 'Free' : inr(b.totalAgreedAmount)}</strong></div>
      </div>

      <div class="card">
        <div class="row-between" style="margin-bottom:8px">
          <h3 style="margin:0;font-size:15px">Direct payment status</h3>
          <span class="status-inline ${statusTone(b.paymentStatus)}">${esc(PAYMENT_LABELS[b.paymentStatus] || b.paymentStatus)}</span>
        </div>
        <div class="notice notice-warning" style="margin-bottom:10px">
          Self-reported — not independently verified. SHARESPACE collects no online card or Razorpay payments at launch; settle directly via UPI or cash.
        </div>
        <div class="kv"><span>Deposit status</span><strong>${esc(labelize(b.depositStatus))}</strong></div>
        <div class="kv"><span>Borrower marked paid</span><strong>${b.borrowerMarkedPaid ? 'Yes' : 'Not yet'}</strong></div>
        <div class="kv"><span>Owner confirmed receipt</span><strong>${b.ownerConfirmedPayment ? 'Yes' : 'Not yet'}</strong></div>
        <p style="font-size:12px;color:var(--ink-muted);margin:8px 0">${esc(b.paymentNote)}</p>
        ${isPart && !b.isFreeSharing ? `<button class="btn btn-sm btn-outline btn-full" id="btn-pay-modal" data-bid="${b.id}">Update Direct Payment Log</button>` : ''}
      </div>
    </div>

    <div style="margin-bottom:16px">
      ${mapWidgetHtml({ approxLabel: l?.approxLocation || 'Pune', exactAddress: b.exactUnlocked ? `Pickup: ${b.pickupLocation} · Return: ${b.returnLocation}` : null, lat: l?.latitude || 18.5204, lng: l?.longitude || 73.8567, peerLat: b.exactUnlocked ? b.borrowerLat : null, peerLng: b.exactUnlocked ? b.borrowerLng : null, revealExact: b.exactUnlocked })}
    </div>

    <div class="card" style="margin-bottom:16px">
      <div class="row-between" style="cursor:pointer" id="toggle-lifecycle">
        <div>
          <h3 style="margin:0;font-size:15px">13-stage booking lifecycle</h3>
          <div style="font-size:12px;color:var(--ink-muted)">${stepIdx >= 0 ? `Stage ${stepIdx + 1} of 11 · ${labelize(b.status)}` : `Status: ${labelize(b.status)}`}</div>
        </div>
        <span>${ui.lifecycleExpanded ? 'Hide' : 'Show all'}</span>
      </div>
      ${ui.lifecycleExpanded ? `<hr class="divider"/><div class="grid-3" style="gap:8px;font-size:12.5px">
        ${LIFECYCLE.map((st, i) => `<div style="color:${stepIdx >= i ? 'var(--ink)' : 'var(--ink-muted)'};font-weight:${stepIdx === i ? '700' : '400'}">${stepIdx >= i ? '✓' : '○'} ${String(i + 1).padStart(2, '0')}. ${labelize(st)}</div>`).join('')}
      </div>` : ''}
    </div>

    <div class="card" style="margin-bottom:16px">
      <h3 style="margin:0 0 10px;font-size:15px">Dual-party handover checklists</h3>
      <div class="grid-2">
        ${[['PICKUP', 'Pickup inspection', pickup], ['RETURN', 'Return inspection', ret]].map(([phase, title, rec]) => `
          <div class="card-subtle">
            <div class="row-between"><strong>${title}</strong><span class="status-inline ${rec?.ownerConfirmed && rec?.borrowerConfirmed ? 'tone-success' : rec ? 'tone-warning' : 'tone-neutral'}">${rec?.ownerConfirmed && rec?.borrowerConfirmed ? 'Dual confirmed' : rec ? 'In progress' : 'Not started'}</span></div>
            ${rec ? `<div style="font-size:12px;color:var(--ink-secondary);margin-top:6px">
              Function: ${rec.powerAndFunctionOk ? '✓' : '–'} · Exterior: ${rec.exteriorCleanOk ? '✓' : '–'} · Accessories: ${rec.accessoriesCompleteOk ? '✓' : '–'} · ID/Serial: ${rec.serialOrIdentityVerified ? '✓' : '–'}
              ${rec.conditionNotes ? `<p style="margin:5px 0">${esc(rec.conditionNotes)}</p>` : ''}
              <div style="color:var(--ink-muted)">Owner: ${rec.ownerConfirmedAt ? fmtDateTime(rec.ownerConfirmedAt) : 'pending'} · Borrower: ${rec.borrowerConfirmedAt ? fmtDateTime(rec.borrowerConfirmedAt) : 'pending'}</div>
            </div>` : '<p style="font-size:12px;color:var(--ink-muted)">Inspect condition together and confirm.</p>'}
            ${isPart && b.status !== 'CANCELLED' ? `<button class="link-action" style="margin-top:6px" data-handover="${b.id}" data-phase="${phase}">${rec ? 'Inspect & confirm' : 'Start checklist'} →</button>` : ''}
          </div>`).join('')}
      </div>
    </div>

    <div class="card">
      <h3 style="margin:0 0 8px;font-size:15px">Evidence-based dispute & resolution</h3>
      ${disp ? `
        <span class="status-inline ${statusTone(disp.status)}">${esc(labelize(disp.category))} · ${esc(labelize(disp.status))}</span>
        <p style="font-size:13px;color:var(--ink-secondary);margin:6px 0">${esc(disp.description)}</p>
        ${disp.evidence?.length ? `<div style="font-size:12px;color:var(--ink-muted)">Evidence: ${esc(disp.evidence.join(' · '))}</div>` : ''}
        ${disp.resolutionDecision ? `<div class="notice notice-info" style="margin-top:8px">Admin decision: ${esc(disp.resolutionDecision)}</div>` : ''}
      ` : `
        <p style="font-size:13px;color:var(--ink-muted);margin:0 0 10px">Moderators inspect locked terms, pickup/return checklists, and messages before making any decision—no automatic penalties.</p>
        ${isPart ? `<div class="row"><button class="btn btn-sm btn-outline" id="btn-dispute-modal" data-bid="${b.id}">Open Dispute</button><button class="btn btn-sm btn-outline" data-go="help" data-tab="1">Support Ticket</button></div>` : ''}
      `}
    </div>
  </main>`;
}

function renderNegotiation(id) {
  const b = ui.data.bookings.find((x) => x.id === id);
  if (!b) return `<main class="container"><div class="card-subtle">Booking not found.</div></main>`;
  const uid = ui.data.currentUser.id;
  const l = listingById(b.listingId);
  const isOwner = b.ownerId === uid;
  const offers = ui.data.offers.filter((o) => o.bookingId === b.id).sort((a, c) => a.createdAt - c.createdAt);
  const latest = offers[offers.length - 1];
  const canNeg = (isOwner || b.borrowerId === uid) && ['REQUEST_SUBMITTED', 'AWAITING_OWNER_RESPONSE', 'NEGOTIATING'].includes(b.status);
  const listedTotal = l && !b.isFreeSharing ? priceFor(l, latest?.proposedUnit || b.rentalUnit) * (latest?.proposedQuantity || b.quantity) : 0;
  const curProp = latest?.proposedPrice ?? b.agreedRentalPrice;
  const midpoint = listedTotal > 0 ? Math.round(((listedTotal + curProp) / 2) / 10) * 10 : 0;
  const variance = listedTotal > 0 ? Math.round(((curProp - listedTotal) / listedTotal) * 100) : 0;
  const draftMsg = isOwner
    ? `Thanks for your offer on ${l?.itemName || 'this item'}. I can meet in the middle at ${inr(midpoint)} with all listed accessories included.`
    : `Hi! I'd love to borrow ${l?.itemName || 'this item'} and will handle it carefully. Would ${inr(Math.round((listedTotal * 0.9) / 10) * 10)} work for this duration?`;

  return `<main class="container" style="max-width:860px">
    <div style="margin-bottom:12px"><button class="btn btn-sm btn-ghost" data-open-booking="${b.id}">← Back to ${esc(b.bookingCode)}</button></div>
    <h1 class="section-title serif">Offer Negotiation Room</h1>
    <p class="section-sub" style="margin-bottom:12px">${esc(l?.itemName || '')} · <span class="status-inline ${statusTone(b.status)}">${esc(labelize(b.status))}</span></p>
    <div class="notice notice-info" style="margin-bottom:16px">Chat never auto-confirms bookings. Both owner and borrower must explicitly accept the same structured offer version.</div>

    <div style="display:flex;flex-direction:column;gap:12px;margin-bottom:20px">
      ${offers.map((o) => {
        const mine = o.proposerId === uid;
        const canResp = canNeg && !mine && o.status === 'PENDING';
        return `<div class="card" style="${o.status === 'PENDING' ? 'border-color:var(--accent)' : ''}">
          <div class="row-between">
            <strong>${esc(o.proposerName)} (${labelize(o.proposerSide)})${mine ? ' · You' : ''}</strong>
            <span class="status-inline ${statusTone(o.status)}">${esc(labelize(o.status))}</span>
          </div>
          <div class="row-between" style="margin-top:6px">
            <span style="font-size:13px;color:var(--ink-secondary)">${o.proposedQuantity} ${UNIT_META[o.proposedUnit]?.short || 'day'} · ${esc(DELIVERY_LABELS[o.deliveryMode] || o.deliveryMode)} · ${fmtDate(o.startMillis)} → ${fmtDate(o.endMillis)}</span>
            <span class="price">${b.isFreeSharing ? 'Free' : inr(o.proposedPrice)}</span>
          </div>
          ${o.note ? `<p style="margin:6px 0 2px;font-size:13px">“${esc(o.note)}”</p>` : ''}
          <div style="font-size:11px;color:var(--ink-muted)">${fmtRel(o.createdAt)}</div>
          ${canResp ? `<hr class="divider"/><div class="row"><button class="btn btn-sm btn-accent" data-accept-offer="${o.id}">Accept & Confirm</button><button class="btn btn-sm btn-outline" data-reject-offer="${o.id}">Decline</button></div>` : ''}
        </div>`;
      }).join('')}
    </div>

    ${canNeg ? `
      <div class="card-accent" style="margin-bottom:16px">
        <div class="row-between">
          <strong style="color:var(--accent);font-size:13px">Smart Negotiation Helper (local · never auto-sent)</strong>
          <button class="btn btn-sm btn-outline" id="prefill-neg" data-price="${isOwner ? midpoint : Math.round((listedTotal * 0.9) / 10) * 10}" data-msg="${esc(draftMsg)}">Prefill draft</button>
        </div>
        <p style="font-size:12.5px;color:var(--ink-secondary);margin:6px 0 0">
          ${listedTotal > 0 ? `Latest offer (${inr(curProp)}) is ${variance === 0 ? 'equal to' : `${Math.abs(variance)}% ${variance < 0 ? 'below' : 'above'}`} listed total (${inr(listedTotal)}). Suggested midpoint: ${inr(midpoint)}.` : 'Free community share — agree on pickup window directly.'}
        </p>
      </div>

      <form id="counter-form" class="card" data-bid="${b.id}">
        <h3 style="margin:0 0 12px;font-size:15px">Submit structured counteroffer</h3>
        <div class="grid-3">
          <div class="field"><label>Unit</label><select class="select" name="unit">${(l ? supportedUnits(l) : [b.rentalUnit]).map((u) => `<option value="${u}" ${(latest?.proposedUnit || b.rentalUnit) === u ? 'selected' : ''}>${UNIT_META[u].label}</option>`).join('')}</select></div>
          <div class="field"><label>Quantity</label><input class="input" type="number" min="1" max="60" name="quantity" value="${latest?.proposedQuantity || b.quantity}"/></div>
          <div class="field"><label>Shift start</label><select class="select" name="dayShift"><option value="0">Keep date</option><option value="1">+1 day</option><option value="2">+2 days</option><option value="7">+1 week</option></select></div>
        </div>
        ${!b.isFreeSharing ? `<div class="grid-2">
          <div class="field"><label>Proposed rental total (₹)</label><input class="input" type="number" min="0" name="price" id="cf-price" value="${curProp}"/></div>
          <div class="field"><label>Delivery fee (₹)</label><input class="input" type="number" min="0" name="deliveryCharge" value="${latest?.proposedDeliveryCharge ?? b.deliveryCharge}"/></div>
        </div>` : ''}
        <div class="field"><label>Delivery mode</label><select class="select" name="deliveryMode">${Object.entries(DELIVERY_LABELS).map(([k, v]) => `<option value="${k}" ${(latest?.deliveryMode || b.deliveryMode) === k ? 'selected' : ''}>${v}</option>`).join('')}</select></div>
        <div class="grid-2">
          <div class="field"><label>Pickup location</label><input class="input" name="pickup" value="${esc(latest?.pickupLocation || b.pickupLocation)}"/></div>
          <div class="field"><label>Return location</label><input class="input" name="ret" value="${esc(latest?.returnLocation || b.returnLocation)}"/></div>
        </div>
        <div class="field"><label>Note</label><textarea class="textarea" name="note" id="cf-note" placeholder="Explain proposed terms..."></textarea></div>
        <button type="submit" class="btn btn-accent btn-full">Send Counteroffer</button>
      </form>
    ` : ''}
  </main>`;
}

function renderAuth() {
  const m = ui.authMode;
  const claimed = ui.data.superAdminClaimed;
  return `<main class="container" style="max-width:480px;padding-top:36px">
    <div class="row-between" style="margin-bottom:18px">
      <button class="btn btn-sm btn-ghost" data-go="home">← Back to SHARESPACE</button>
      <div class="brand" style="font-size:13px">${brandLogoHtml(28)}<span>SHARESPACE</span></div>
    </div>
    <h1 class="section-title serif">${m === 'REGISTER' ? 'Create account' : m === 'CLAIM_ADMIN' ? 'Initialize Super Admin' : m === 'RESET' ? 'Reset password' : 'Welcome back'}</h1>
    <p class="section-sub" style="margin-bottom:16px">
      ${m === 'REGISTER' ? 'Public signups start as Member (USER).' : m === 'CLAIM_ADMIN' ? 'One-time first-run owner setup. Permanently locks after claim.' : m === 'RESET' ? 'Generate a one-time local code to set a new password.' : 'Sign in with your SHARESPACE email and password.'}
    </p>
    ${(m === 'LOGIN' || m === 'REGISTER') ? `<div class="segmented" style="margin-bottom:16px">
      <button class="seg-btn ${m === 'LOGIN' ? 'active' : ''}" data-auth-mode="LOGIN">Sign in</button>
      <button class="seg-btn ${m === 'REGISTER' ? 'active' : ''}" data-auth-mode="REGISTER">Create account</button>
    </div>` : ''}

    ${m === 'CLAIM_ADMIN' && claimed ? `<div class="card">
      <strong>Bootstrap locked</strong>
      <p style="font-size:13px;color:var(--ink-secondary)">A Super Admin account has already been claimed on this database. Sign in with that account.</p>
      <button class="btn btn-primary btn-full" data-auth-mode="LOGIN">Go to Sign in</button>
    </div>` : `<form id="auth-form" class="card">
      <div id="auth-err"></div>
      ${(m === 'REGISTER' || m === 'CLAIM_ADMIN') ? `<div class="field"><label>Full name</label><input class="input" name="name" required/></div>` : ''}
      <div class="field"><label>Email address${m === 'CLAIM_ADMIN' ? ' (assigned owner)' : ''}</label><input class="input" type="email" name="email" required value="${m === 'CLAIM_ADMIN' ? esc(ui.data.designatedOwnerEmail || 'nishaantwayal@gmail.com') : ''}" ${m === 'CLAIM_ADMIN' ? 'readonly' : ''}/>${m === 'CLAIM_ADMIN' ? '<span style="font-size:11.5px;color:var(--ink-muted);display:block;margin-top:4px">Super Admin control is exclusively assigned to this owner address.</span>' : ''}</div>
      ${m === 'RESET' ? (ui.resetIssuedCode ? `
        <div class="notice notice-success" style="margin-bottom:10px">Local one-time code: <strong class="mono">${esc(ui.resetIssuedCode)}</strong></div>
        <div class="field"><label>Reset code</label><input class="input mono" name="code" required/></div>
        <div class="field"><label>New password (8+ chars, letters & number)</label><input class="input" type="password" name="newPassword" required/></div>
        <button type="submit" class="btn btn-accent btn-full">Update password</button>
      ` : `<button type="submit" class="btn btn-primary btn-full">Generate local reset code</button>`) : `
        <div class="field"><label>Password ${m !== 'LOGIN' ? '(8+ chars, letters & number)' : ''}</label><input class="input" type="password" name="password" required/></div>
        ${(m === 'REGISTER' || m === 'CLAIM_ADMIN') ? `<div class="field"><label>Confirm password</label><input class="input" type="password" name="confirm" required/></div>` : ''}
        ${m === 'REGISTER' ? `<div class="grid-2"><div class="field"><label>City</label><input class="input" name="city" value="Pune"/></div><div class="field"><label>Neighborhood</label><input class="input" name="area" value="Koregaon Park"/></div></div>` : ''}
        ${m === 'CLAIM_ADMIN' ? `<div class="field"><label>Primary city</label><input class="input" name="city" value="Pune"/></div><p style="font-size:12px;color:var(--ink-muted)">No default admin password exists. Your password is hashed with salted PBKDF2-HMAC-SHA256.</p>` : ''}
        <button type="submit" class="btn ${m === 'CLAIM_ADMIN' ? 'btn-accent' : 'btn-primary'} btn-full">${m === 'REGISTER' ? 'Create Member Account' : m === 'CLAIM_ADMIN' ? 'Claim Super Admin & Lock Setup' : 'Sign in'}</button>
      `}
      <div class="row-between" style="margin-top:12px;font-size:12.5px">
        ${m === 'LOGIN' ? `<button type="button" class="link-action" data-auth-mode="RESET">Forgot password?</button>${!claimed ? `<button type="button" class="link-action" data-auth-mode="CLAIM_ADMIN">Owner setup</button>` : ''}` : `<button type="button" class="link-action" data-auth-mode="LOGIN">Back to Sign in</button>`}
      </div>
    </form>`}
    <p style="font-size:11.5px;color:var(--ink-muted);margin-top:12px">Sample community profiles in the seeded catalog are locked and cannot be signed into.</p>
  </main>`;
}

function renderDashboard() {
  const u = ui.data.currentUser;
  const myListings = ui.data.listings.filter((l) => l.ownerId === u.id && l.status !== 'DELETED');
  const borrowing = ui.data.bookings.filter((b) => b.borrowerId === u.id && !['COMPLETED', 'CANCELLED'].includes(b.status)).length;
  const incoming = ui.data.bookings.filter((b) => b.ownerId === u.id && ['REQUEST_SUBMITTED', 'AWAITING_OWNER_RESPONSE', 'NEGOTIATING'].includes(b.status)).length;
  return `<main class="container" style="max-width:920px">
    <div class="card" style="margin-bottom:16px">
      <div class="row-between row-wrap">
        <div class="row">
          <div class="avatar" style="width:56px;height:56px;font-size:17px">${esc(u.avatarInitials)}</div>
          <div>
            <h1 style="margin:0;font-size:22px">${esc(u.name)}</h1>
            <div style="font-size:12.5px;color:var(--ink-muted)">${esc(labelize(u.role))} · ${esc(u.approxLocation)}, ${esc(u.city)} · Joined ${fmtDateFull(u.memberSince)}</div>
            <div style="font-size:12px;color:var(--ink-secondary)">${u.reviewCount ? `★ ${u.rating.toFixed(1)} · ${u.reviewCount} reviews · ` : ''}${u.completedRentals} completed rentals</div>
          </div>
        </div>
        <div class="row">
          <button class="btn btn-sm btn-accent" data-go="list-form">+ List item</button>
          <button class="btn btn-sm btn-outline" id="logout-btn">Sign out</button>
        </div>
      </div>
    </div>

    ${isAdmin() ? `<div class="card" style="background:var(--admin-navy);color:var(--admin-ink);border-color:var(--admin-border);margin-bottom:16px;cursor:pointer" data-go="admin">
      <div class="row-between">
        <div>
          <div style="font-weight:700;font-size:15px">${esc(labelize(u.role))} Control Center</div>
          <div style="font-size:12.5px;color:var(--admin-muted)">12 sections · Live KPIs, moderation, disputes, support desk, charts & immutable audit logs</div>
        </div>
        <span style="color:#43b39f;font-weight:600">Open →</span>
      </div>
    </div>` : (!ui.data.superAdminClaimed ? `<div class="card-accent" style="margin-bottom:16px;cursor:pointer" data-go="auth" data-mode="CLAIM_ADMIN">
      <div class="row-between"><div><strong>Owner first-run setup</strong><div style="font-size:12px;color:var(--ink-secondary)">Claim the one-time Super Admin account before sharing.</div></div><span style="color:var(--accent)">Claim →</span></div>
    </div>` : '')}

    <div class="grid-3" style="margin-bottom:16px">
      <div class="card" style="cursor:pointer" data-go="my-listings"><div class="kpi-val">${myListings.length}</div><div class="kpi-label">My listings</div></div>
      <div class="card" style="cursor:pointer" data-go="bookings" data-tab="0"><div class="kpi-val">${borrowing}</div><div class="kpi-label">Active borrowings</div></div>
      <div class="card" style="cursor:pointer" data-go="bookings" data-tab="2"><div class="kpi-val">${incoming}</div><div class="kpi-label">Pending requests</div></div>
    </div>

    <div class="grid-2">
      ${[
        ['My Listings', `${myListings.length} items · edit, pause, view stats`, 'my-listings'],
        ['Saved Favorites', `${ui.data.favoriteIds.length} bookmarked listings`, 'favorites'],
        ['Messages', `${ui.data.messages.filter((m) => m.receiverId === u.id && !m.isRead).length} unread`, 'chat'],
        ['Notifications', `${ui.data.notifications.filter((n) => !n.isRead).length} unread`, 'notifications'],
        ['Ratings & Reviews', `${u.reviewCount} received · transaction-linked`, 'reviews'],
        ['Help & Support Tickets', 'Browse FAQs & open tracked tickets', 'help'],
        ['Public Profile', 'See how neighbors view your account', 'profile'],
        ['Account Settings', 'Theme, motion, verification & password', 'settings'],
      ].map(([t, s, r]) => `<div class="card" style="cursor:pointer" data-go="${r}"><div class="row-between"><div><strong>${t}</strong><div style="font-size:12px;color:var(--ink-muted)">${s}</div></div><span style="color:var(--ink-muted)">→</span></div></div>`).join('')}
    </div>
  </main>`;
}

function renderHelp() {
  const pubFaqs = ui.data.faqs.filter((f) => f.isPublished);
  const q = ui.helpQuery.trim().toLowerCase();
  const filtered = pubFaqs.filter((f) =>
    (ui.helpTopic === 'All' || f.category === ui.helpTopic) &&
    (!q || f.question.toLowerCase().includes(q) || f.answer.toLowerCase().includes(q) || f.category.toLowerCase().includes(q))
  );
  const user = ui.data.currentUser;
  const openTicket = ui.activeTicketId ? ui.data.tickets.find((t) => t.id === ui.activeTicketId) : null;

  return `<main class="container" style="max-width:920px">
    <h1 class="section-title serif">Help & Support</h1>
    <p class="section-sub" style="margin-bottom:16px">Searchable guides across all 10 marketplace topics and tracked support tickets.</p>
    <div class="segmented" style="margin-bottom:18px">
      <button class="seg-btn ${ui.helpTab === 0 ? 'active' : ''}" data-help-tab="0">FAQ & Guides</button>
      <button class="seg-btn ${ui.helpTab === 1 ? 'active' : ''}" data-help-tab="1">Support Tickets</button>
    </div>

    ${ui.helpTab === 0 ? `
      <input class="input" id="help-search" value="${esc(ui.helpQuery)}" placeholder="Ask a question or search guides..." style="margin-bottom:12px"/>
      <div class="chip-row" style="margin-bottom:14px">
        ${HELP_TOPICS.map((t) => `<button class="chip ${ui.helpTopic === t ? 'active' : ''}" data-help-topic="${esc(t)}">${esc(t)}</button>`).join('')}
      </div>
      <div style="display:flex;flex-direction:column;gap:8px">
        ${filtered.map((f) => {
          const open = ui.faqExpanded === f.id;
          return `<div class="acc-item" data-faq="${f.id}">
            <div style="font-size:11px;color:var(--accent);font-weight:600">${esc(f.category)}</div>
            <div class="row-between"><strong>${esc(f.question)}</strong><span>${open ? '−' : '+'}</span></div>
            ${open ? `<p style="margin:8px 0 0;font-size:13px;color:var(--ink-secondary)">${esc(f.answer)}</p>` : ''}
          </div>`;
        }).join('') || '<div class="card-subtle">No matching FAQs.</div>'}
      </div>
    ` : !user ? `<div class="card-subtle" style="text-align:center;padding:36px">
      <p>Sign in to open and track support tickets.</p>
      <button class="btn btn-primary" data-go="auth" data-mode="LOGIN">Sign in</button>
    </div>` : openTicket ? `
      <button class="btn btn-sm btn-ghost" id="close-ticket-detail" style="margin-bottom:10px">← All tickets</button>
      <div class="card" style="margin-bottom:12px">
        <div class="row-between"><span class="mono" style="font-size:12px">${esc(openTicket.ticketCode)} · ${esc(openTicket.priority)}</span><span class="status-inline ${statusTone(openTicket.status)}">${esc(labelize(openTicket.status))}</span></div>
        <h3 style="margin:6px 0">${esc(openTicket.subject)}</h3>
        <div style="font-size:12px;color:var(--accent)">${esc(openTicket.category)}</div>
        <p style="font-size:13px;color:var(--ink-secondary)">${esc(openTicket.description)}</p>
      </div>
      <div style="display:flex;flex-direction:column;gap:8px;margin-bottom:12px">
        ${ui.data.supportMessages.filter((m) => m.ticketId === openTicket.id).map((m) => `<div class="${m.isInternal ? 'notice notice-warning' : m.isStaff ? 'card-accent' : 'card'}">
          <div class="row-between" style="font-size:12px"><strong>${esc(m.senderName)}${m.isInternal ? ' · Internal note' : m.isStaff ? ' · Support' : ''}</strong><span style="color:var(--ink-muted)">${fmtRel(m.createdAt)}</span></div>
          <p style="margin:4px 0 0;font-size:13px">${esc(m.body)}</p>
        </div>`).join('')}
      </div>
      <form id="ticket-reply-form" data-tid="${openTicket.id}" class="row">
        <input class="input" name="body" required placeholder="Write a reply..."/>
        <button type="submit" class="btn btn-accent">Send</button>
      </form>
    ` : `
      <div style="margin-bottom:14px"><button class="btn btn-accent" id="btn-new-ticket">+ New Support Ticket</button></div>
      <div style="display:flex;flex-direction:column;gap:10px">
        ${ui.data.tickets.map((t) => `<div class="card" style="cursor:pointer" data-open-ticket="${t.id}">
          <div class="row-between"><span class="mono" style="font-size:12px">${esc(t.ticketCode)} · ${esc(t.priority)}</span><span class="status-inline ${statusTone(t.status)}">${esc(labelize(t.status))}</span></div>
          <div style="font-weight:600;margin-top:4px">${esc(t.subject)}</div>
          <div style="font-size:12px;color:var(--ink-muted)">${esc(t.category)} · Updated ${fmtRel(t.updatedAt)}</div>
        </div>`).join('') || '<div class="card-subtle">No support tickets yet.</div>'}
      </div>
    `}
  </main>`;
}

function renderChat() {
  const uid = ui.data.currentUser.id;
  const mine = ui.data.messages.filter((m) => m.senderId === uid || m.receiverId === uid);
  const grouped = new Map();
  mine.forEach((m) => {
    if (!grouped.has(m.threadKey)) grouped.set(m.threadKey, []);
    grouped.get(m.threadKey).push(m);
  });
  const threads = [...grouped.entries()].sort((a, b) => b[1][b[1].length - 1].createdAt - a[1][a[1].length - 1].createdAt);
  const activeMsgs = ui.activeThreadKey ? (grouped.get(ui.activeThreadKey) || []) : [];
  const resolvedPeerId = ui.chatPeerId || (activeMsgs[0] ? (activeMsgs[0].senderId === uid ? activeMsgs[0].receiverId : activeMsgs[0].senderId) : null);
  const peer = resolvedPeerId ? userById(resolvedPeerId) : null;

  return `<main class="container">
    <h1 class="section-title serif" style="margin-bottom:14px">Messages</h1>
    <div class="chat-shell">
      <div class="card" style="padding:10px;display:flex;flex-direction:column;gap:6px">
        ${threads.length === 0 ? `<div style="padding:18px;font-size:13px;color:var(--ink-muted)">No conversations yet. Message an owner from any listing.</div>` : threads.map(([key, msgs]) => {
          const last = msgs[msgs.length - 1];
          const pid = last.senderId === uid ? last.receiverId : last.senderId;
          const p = userById(pid);
          const unread = msgs.filter((m) => m.receiverId === uid && !m.isRead).length;
          return `<div style="padding:10px;border-radius:6px;cursor:pointer;background:${ui.activeThreadKey === key ? 'var(--accent-tint)' : 'transparent'}" data-thread="${esc(key)}" data-peer="${pid}" data-lid="${last.listingId || ''}" data-bid="${last.bookingId || ''}">
            <div class="row-between"><strong style="font-size:13px">${esc(p?.name || 'Member')}</strong><span style="font-size:11px;color:var(--ink-muted)">${fmtRel(last.createdAt)}</span></div>
            <div style="font-size:12px;color:var(--ink-muted);white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${unread ? `(${unread}) ` : ''}${esc(last.body)}</div>
          </div>`;
        }).join('')}
      </div>
      <div class="card" style="display:flex;flex-direction:column;min-height:460px">
        ${resolvedPeerId ? `
          <div class="row-between" style="padding-bottom:10px;border-bottom:1px solid var(--border-subtle)">
            <div><strong>${esc(peer?.name || 'Member')}</strong><div style="font-size:11.5px;color:var(--ink-muted)">Reminder: Chat never auto-confirms bookings. Use Offers to finalize terms.</div></div>
            ${ui.chatBookingId ? `<button class="btn btn-sm btn-outline" data-open-booking="${ui.chatBookingId}">View booking</button>` : ''}
          </div>
          <div style="flex:1;overflow-y:auto;padding:14px 0;display:flex;flex-direction:column;gap:8px">
            ${activeMsgs.map((m) => `<div class="chat-bubble ${m.senderId === uid ? 'mine' : 'theirs'}"><div>${esc(m.body)}</div><div style="font-size:10px;opacity:0.7;margin-top:3px">${fmtRel(m.createdAt)}</div></div>`).join('') || '<div style="color:var(--ink-muted);font-size:13px">Start the conversation below.</div>'}
          </div>
          <form id="chat-send-form" class="row" style="padding-top:10px;border-top:1px solid var(--border-subtle)">
            <input class="input" name="body" required placeholder="Write a message..."/>
            <button type="submit" class="btn btn-accent">Send</button>
          </form>
        ` : `<div style="margin:auto;color:var(--ink-muted);font-size:13px">Select a conversation thread to view messages.</div>`}
      </div>
    </div>
  </main>`;
}

function renderAdmin() {
  const sec = ui.adminSection;
  const d = ui.data;
  const pendingCount = d.listings.filter((l) => l.status === 'PENDING_REVIEW').length + d.reports.filter((r) => r.status === 'OPEN').length;
  const dispCount = d.disputes.filter((x) => x.status === 'OPEN' || x.status === 'UNDER_REVIEW').length;
  const tickCount = d.tickets.filter((x) => !['RESOLVED', 'CLOSED'].includes(x.status)).length;

  let body = '';
  if (sec === 'OVERVIEW') {
    const seven = Date.now() - 7 * DAY_MS;
    const nonDel = d.listings.filter((l) => l.status !== 'DELETED');
    const vol = d.bookings.filter((b) => !b.isFreeSharing && b.status !== 'CANCELLED').reduce((s, b) => s + b.agreedRentalPrice + b.deliveryCharge, 0);
    const kpis = [
      ['Total users', d.users.length, 'USERS'],
      ['Active users', d.users.filter((u) => !u.isSuspended).length, 'USERS'],
      ['New users (7d)', d.users.filter((u) => u.memberSince >= seven).length, 'USERS'],
      ['Total listings', nonDel.length, 'LISTINGS'],
      ['Active listings', nonDel.filter((l) => l.status === 'ACTIVE').length, 'LISTINGS'],
      ['Free listings', nonDel.filter((l) => l.sharingType === 'FREE').length, 'LISTINGS'],
      ['Paid listings', nonDel.filter((l) => l.sharingType === 'PAID').length, 'LISTINGS'],
      ['Pending review', nonDel.filter((l) => l.status === 'PENDING_REVIEW').length, 'LISTINGS'],
      ['Total bookings', d.bookings.length, 'BOOKINGS'],
      ['Pending requests', d.bookings.filter((b) => ['REQUEST_SUBMITTED', 'AWAITING_OWNER_RESPONSE', 'NEGOTIATING'].includes(b.status)).length, 'BOOKINGS'],
      ['Active rentals', d.bookings.filter((b) => ['CONFIRMED', 'READY_FOR_PICKUP', 'PICKED_UP', 'ACTIVE_RENTAL', 'RETURN_PENDING'].includes(b.status)).length, 'BOOKINGS'],
      ['Completed', d.bookings.filter((b) => b.status === 'COMPLETED').length, 'BOOKINGS'],
      ['Cancelled', d.bookings.filter((b) => b.status === 'CANCELLED').length, 'BOOKINGS'],
      ['Recorded volume', inr(vol), 'PAYMENTS'],
      ['Platform fee rev.', '₹0', 'PAYMENTS'],
      ['Open disputes', dispCount, 'DISPUTES'],
      ['Open tickets', tickCount, 'SUPPORT'],
      ['Open reports', d.reports.filter((r) => r.status === 'OPEN').length, 'LISTINGS'],
    ];
    body = `<p style="color:var(--ink-muted);margin:0 0 16px;font-size:13px">Live server database metrics · Online card collection is off at launch (₹0 platform revenue).</p>
      <div class="grid-3">${kpis.map(([lbl, val, target]) => `<div class="card" style="cursor:pointer" data-admin-sec="${target}"><div class="kpi-val">${esc(val)}</div><div class="kpi-label">${esc(lbl)}</div></div>`).join('')}</div>`;
  } else if (sec === 'USERS') {
    body = `<div style="display:flex;flex-direction:column;gap:10px">${d.users.map((u) => {
      const self = u.id === d.currentUser.id;
      return `<div class="card"><div class="row-between row-wrap">
        <div>
          <strong>${esc(u.name)}${self ? ' (You)' : ''}</strong>
          <div class="mono" style="font-size:11.5px;color:var(--ink-muted)">${esc(u.email || '')}</div>
          <div style="font-size:12px;color:var(--ink-secondary)">${esc(u.approxLocation)}, ${esc(u.city)} · Joined ${fmtDateFull(u.memberSince)}</div>
        </div>
        <div class="row">
          <span class="status-inline ${u.isSuspended ? 'tone-danger' : 'tone-success'}">${u.isSuspended ? 'Suspended' : labelize(u.role)}</span>
          ${!self ? `<button class="btn btn-sm btn-outline" data-adm-susp="${u.id}" data-val="${!u.isSuspended}">${u.isSuspended ? 'Reactivate' : 'Suspend'}</button>` : ''}
          ${!self && isSuperAdmin() ? `<select class="select" style="width:auto;height:32px;font-size:12px" data-adm-role="${u.id}">
            ${['USER', 'ADMIN', 'SUPER_ADMIN'].map((r) => `<option value="${r}" ${u.role === r ? 'selected' : ''}>${labelize(r)}</option>`).join('')}
          </select>` : ''}
        </div>
      </div></div>`;
    }).join('')}</div>`;
  } else if (sec === 'LISTINGS') {
    body = `<div class="segmented" style="margin-bottom:14px">
      <button class="seg-btn ${ui.adminListingsTab === 0 ? 'active' : ''}" data-al-tab="0">Listings (${d.listings.length})</button>
      <button class="seg-btn ${ui.adminListingsTab === 1 ? 'active' : ''}" data-al-tab="1">Reports (${d.reports.filter((r) => r.status === 'OPEN').length})</button>
    </div>` + (ui.adminListingsTab === 0
      ? `<div style="display:flex;flex-direction:column;gap:10px">${d.listings.map((l) => {
          const risk = analyzeRisk(l);
          return `<div class="card" style="${l.status === 'PENDING_REVIEW' ? 'border-color:var(--warning)' : ''}">
            <div class="row-between row-wrap">
              <div><strong>${esc(l.itemName)}</strong><div style="font-size:12px;color:var(--ink-muted)">${esc(userById(l.ownerId)?.name || '')} · ${esc(primaryPrice(l))} · Risk: <strong>${risk.level}</strong></div>
              ${risk.flags.length ? `<div style="font-size:11.5px;color:var(--warning)">Flags: ${esc(risk.flags.join(' · '))}</div>` : ''}</div>
              <span class="status-inline ${statusTone(l.status)}">${esc(labelize(l.status))}</span>
            </div>
            <div class="row row-wrap" style="margin-top:8px">
              <button class="btn btn-sm btn-outline" data-adm-mod="${l.id}" data-st="ACTIVE">Approve</button>
              <button class="btn btn-sm btn-outline" data-adm-mod="${l.id}" data-st="REJECTED">Reject</button>
              <button class="btn btn-sm btn-danger" data-adm-mod="${l.id}" data-st="SUSPENDED">Suspend</button>
              <button class="btn btn-sm btn-ghost" data-open-item="${l.id}">View</button>
            </div>
          </div>`;
        }).join('')}</div>`
      : `<div style="display:flex;flex-direction:column;gap:10px">${d.reports.map((r) => `<div class="card">
          <div class="row-between"><strong class="mono">${esc(r.targetType)} #${r.targetId}</strong><span class="status-inline ${r.status === 'OPEN' ? 'tone-warning' : 'tone-success'}">${esc(r.status)}</span></div>
          <p style="font-size:13px;margin:6px 0">${esc(r.reason)}</p>
          ${r.status === 'OPEN' ? `<div class="row"><button class="btn btn-sm btn-accent" data-adm-rep="${r.id}" data-st="ACTIONED">Mark actioned</button><button class="btn btn-sm btn-outline" data-adm-rep="${r.id}" data-st="DISMISSED">Dismiss</button></div>` : ''}
        </div>`).join('') || '<div class="card-subtle">No reports.</div>'}</div>`);
  } else if (sec === 'BOOKINGS') {
    body = `<p style="font-size:12.5px;color:var(--ink-muted);margin:0 0 12px">Read-only immutable booking audit view.</p>
      <div style="display:flex;flex-direction:column;gap:10px">${d.bookings.map((b) => `<div class="card" style="cursor:pointer" data-open-booking="${b.id}">
        <div class="row-between"><span class="mono" style="font-size:12px">${esc(b.bookingCode)} · v${b.agreementVersion}</span><span class="status-inline ${statusTone(b.status)}">${esc(labelize(b.status))}</span></div>
        <div style="font-weight:600;margin-top:4px">${esc(listingById(b.listingId)?.itemName || '')}</div>
        <div class="row-between" style="font-size:12.5px;color:var(--ink-muted)"><span>${esc(userById(b.ownerId)?.name || '')} → ${esc(userById(b.borrowerId)?.name || '')}</span><strong class="tnum" style="color:var(--ink)">${b.isFreeSharing ? 'Free' : inr(b.totalAgreedAmount)}</strong></div>
      </div>`).join('')}</div>`;
  } else if (sec === 'PAYMENTS') {
    const paid = d.bookings.filter((b) => b.paymentStatus === 'PAID_MANUALLY_CONFIRMED').reduce((s, b) => s + b.totalAgreedAmount, 0);
    const direct = d.bookings.filter((b) => b.paymentStatus === 'PAYMENT_ARRANGED_DIRECTLY').reduce((s, b) => s + b.totalAgreedAmount, 0);
    const dep = d.bookings.filter((b) => b.depositStatus === 'HELD_DIRECTLY').reduce((s, b) => s + b.securityDeposit, 0);
    body = `<div class="notice notice-warning" style="margin-bottom:14px">All figures are self-reported peer payments (cash / UPI). SHARESPACE holds ₹0 funds at launch.</div>
      <div class="grid-3" style="margin-bottom:14px">
        <div class="card"><div class="kpi-val">${inr(paid)}</div><div class="kpi-label">Manually confirmed</div></div>
        <div class="card"><div class="kpi-val">${inr(direct)}</div><div class="kpi-label">Arranged directly</div></div>
        <div class="card"><div class="kpi-val">${inr(dep)}</div><div class="kpi-label">Deposits held directly</div></div>
      </div>
      <div style="margin-bottom:14px"><button class="btn btn-accent" id="btn-export-csv">Download Payments CSV</button></div>
      <div style="display:flex;flex-direction:column;gap:8px">${d.bookings.filter((b) => !b.isFreeSharing).map((b) => `<div class="card row-between row-wrap">
        <div><strong class="mono">${esc(b.bookingCode)}</strong> · <span class="status-inline ${statusTone(b.paymentStatus)}">${esc(PAYMENT_LABELS[b.paymentStatus] || b.paymentStatus)}</span>
        <div style="font-size:12px;color:var(--ink-muted)">Rental ${inr(b.agreedRentalPrice)} · Deposit ${inr(b.securityDeposit)} (${esc(b.depositStatus)})</div></div>
        <strong class="price">${inr(b.totalAgreedAmount)}</strong>
      </div>`).join('')}</div>`;
  } else if (sec === 'DISPUTES') {
    body = `<div style="display:flex;flex-direction:column;gap:12px">${d.disputes.map((dp) => `<div class="card">
      <div class="row-between"><strong>Booking #${dp.bookingId} · ${esc(labelize(dp.category))}</strong><span class="status-inline ${statusTone(dp.status)}">${esc(labelize(dp.status))}</span></div>
      <p style="font-size:13px;color:var(--ink-secondary)">${esc(dp.description)}</p>
      ${dp.evidence?.length ? `<div style="font-size:12px;color:var(--accent)">Evidence: ${esc(dp.evidence.join(' · '))}</div>` : ''}
      ${dp.resolutionDecision ? `<div class="notice notice-info" style="margin-top:8px">Decision: ${esc(dp.resolutionDecision)}</div>` : ''}
      <div class="row row-wrap" style="margin-top:10px">
        <button class="btn btn-sm btn-outline" data-open-booking="${dp.bookingId}">Inspect booking</button>
        <button class="btn btn-sm btn-accent" data-adm-disp="${dp.id}" data-st="RESOLVED">Resolve</button>
        <button class="btn btn-sm btn-outline" data-adm-disp="${dp.id}" data-st="DISMISSED">Dismiss</button>
      </div>
    </div>`).join('') || '<div class="card-subtle">No disputes.</div>'}</div>`;
  } else if (sec === 'SUPPORT') {
    body = `<div style="display:flex;flex-direction:column;gap:12px">${d.tickets.map((t) => {
      const msgs = d.supportMessages.filter((m) => m.ticketId === t.id);
      return `<div class="card">
        <div class="row-between"><span class="mono">${esc(t.ticketCode)} · ${esc(t.priority)}</span><span class="status-inline ${statusTone(t.status)}">${esc(labelize(t.status))}</span></div>
        <h4 style="margin:6px 0">${esc(t.subject)}</h4>
        <p style="font-size:13px;color:var(--ink-secondary)">${esc(t.description)}</p>
        <div class="chip-row wrap" style="margin:8px 0">
          ${['OPEN', 'IN_PROGRESS', 'WAITING_FOR_USER', 'RESOLVED', 'CLOSED'].map((st) => `<button class="chip ${t.status === st ? 'active' : ''}" data-adm-tst="${t.id}" data-st="${st}">${labelize(st)}</button>`).join('')}
        </div>
        ${msgs.map((m) => `<div style="font-size:12px;padding:6px 8px;margin-top:4px;border-radius:4px;background:${m.isInternal ? 'var(--warning-bg)' : 'var(--surface-subtle)'}"><strong>${esc(m.senderName)}${m.isInternal ? ' (INTERNAL)' : ''}:</strong> ${esc(m.body)}</div>`).join('')}
        <form class="adm-ticket-reply row row-wrap" data-tid="${t.id}" style="margin-top:8px">
          <input class="input" name="body" required placeholder="Reply or internal note..." style="flex:1;min-width:180px"/>
          <label style="font-size:12px;display:flex;align-items:center;gap:4px"><input type="checkbox" name="isInternal"/> Internal</label>
          <button type="submit" class="btn btn-sm btn-accent">Send</button>
        </form>
      </div>`;
    }).join('')}</div>`;
  } else if (sec === 'ANALYTICS') {
    const nonDel = d.listings.filter((l) => l.status !== 'DELETED');
    const free = nonDel.filter((l) => l.sharingType === 'FREE').length;
    const paid = nonDel.length - free;
    const catCounts = d.categories.map((c) => [c.name, nonDel.filter((l) => l.categoryId === c.id).length]).filter((x) => x[1] > 0).sort((a, b) => b[1] - a[1]);
    const maxC = Math.max(1, ...catCounts.map((x) => x[1]));
    const comp = d.bookings.filter((b) => b.status === 'COMPLETED').length;
    const canc = d.bookings.filter((b) => b.status === 'CANCELLED').length;
    body = `<div class="grid-2" style="margin-bottom:14px">
      <div class="card"><div class="kpi-val">${d.bookings.length ? Math.round((comp * 100) / d.bookings.length) : 0}%</div><div class="kpi-label">Booking completion rate</div></div>
      <div class="card"><div class="kpi-val">${d.bookings.length ? Math.round((canc * 100) / d.bookings.length) : 0}%</div><div class="kpi-label">Cancellation rate</div></div>
    </div>
    <div class="grid-2">
      <div class="card"><h3 style="margin:0 0 12px;font-size:15px">Popular categories</h3>
        ${catCounts.map(([name, val]) => `<div class="bar-row"><div class="row-between" style="font-size:12px"><span>${esc(name)}</span><strong class="tnum">${val}</strong></div><div class="bar-track"><div class="bar-fill" style="width:${(val / maxC) * 100}%"></div></div></div>`).join('')}
      </div>
      <div class="card"><h3 style="margin:0 0 12px;font-size:15px">Free vs Paid split</h3>
        <div class="bar-row"><div class="row-between" style="font-size:12px"><span>Paid rentals</span><strong class="tnum">${paid}</strong></div><div class="bar-track"><div class="bar-fill" style="width:${nonDel.length ? (paid / nonDel.length) * 100 : 0}%;background:var(--ink)"></div></div></div>
        <div class="bar-row"><div class="row-between" style="font-size:12px"><span>Free community shares</span><strong class="tnum">${free}</strong></div><div class="bar-track"><div class="bar-fill" style="width:${nonDel.length ? (free / nonDel.length) * 100 : 0}%"></div></div></div>
        <hr class="divider"/>
        <h3 style="margin:0 0 10px;font-size:15px">Rental duration mix</h3>
        ${Object.entries(UNIT_META).map(([k, v]) => {
          const cnt = d.bookings.filter((b) => b.rentalUnit === k).length;
          return `<div class="bar-row"><div class="row-between" style="font-size:12px"><span>${v.label}</span><strong class="tnum">${cnt}</strong></div><div class="bar-track"><div class="bar-fill" style="width:${d.bookings.length ? (cnt / d.bookings.length) * 100 : 0}%"></div></div></div>`;
        }).join('')}
      </div>
    </div>`;
  } else if (sec === 'CATEGORIES') {
    body = `<div class="grid-2">${d.categories.map((c) => `<div class="card row-between">
      <div><strong>${esc(c.name)}</strong><div style="font-size:12px;color:var(--ink-muted)">${esc(c.subcategoriesCsv)}</div></div>
      <span class="status-inline ${c.isActive ? 'tone-success' : 'tone-neutral'}">${c.isActive ? 'Active' : 'Hidden'}</span>
    </div>`).join('')}</div>`;
  } else if (sec === 'FAQS') {
    body = `${isSuperAdmin() ? `<div style="margin-bottom:12px"><button class="btn btn-accent" id="btn-new-faq">+ Add FAQ</button></div>` : ''}
      <div style="display:flex;flex-direction:column;gap:8px">${d.faqs.map((f) => `<div class="card row-between row-wrap">
        <div style="flex:1"><div style="font-size:11px;color:var(--accent)">${esc(f.category)}</div><strong>${esc(f.question)}</strong><div style="font-size:12.5px;color:var(--ink-muted)">${esc(f.answer)}</div></div>
        ${isSuperAdmin() ? `<button class="btn btn-sm btn-danger" data-del-faq="${f.id}">Delete</button>` : ''}
      </div>`).join('')}</div>`;
  } else if (sec === 'SETTINGS') {
    body = `<div style="display:flex;flex-direction:column;gap:10px">${d.settings.map((s) => `<div class="card">
      <div class="row-between"><strong>${esc(s.label)}</strong><span style="font-size:11px;color:var(--ink-muted)">by ${esc(s.updatedBy)}</span></div>
      <div style="font-size:12px;color:var(--ink-muted);margin-bottom:8px">${esc(s.description)}</div>
      <form class="adm-setting-form row" data-key="${esc(s.settingKey)}">
        <input class="input" name="value" value="${esc(s.settingValue)}" ${!isSuperAdmin() ? 'disabled' : ''}/>
        ${isSuperAdmin() ? `<button type="submit" class="btn btn-sm btn-accent">Save</button>` : ''}
      </form>
    </div>`).join('')}</div>`;
  } else if (sec === 'AUDIT_LOGS') {
    body = `<p style="font-size:12.5px;color:var(--ink-muted);margin:0 0 12px">Append-only immutable audit trail (${d.auditLogs.length} entries).</p>
      <div style="display:flex;flex-direction:column;gap:8px">${d.auditLogs.map((a) => `<div class="card">
        <div class="row-between"><strong class="mono" style="color:var(--accent);font-size:12px">${esc(a.action)}</strong><span style="font-size:11.5px;color:var(--ink-muted)">${fmtDateTime(a.createdAt)}</span></div>
        <div style="font-size:12.5px">${esc(a.affectedResource)} #${esc(a.resourceId)} · by ${esc(a.adminEmail)}</div>
        ${a.previousValue || a.updatedValue ? `<div class="mono" style="font-size:11px;color:var(--ink-muted)">${esc(a.previousValue || '∅')} → ${esc(a.updatedValue || '∅')}</div>` : ''}
      </div>`).join('')}</div>`;
  }

  return `<div class="admin-shell">
    <aside class="admin-sidebar">
      <div class="row" style="padding:8px 12px 14px;border-bottom:1px solid var(--admin-border);margin-bottom:8px;gap:10px">
        ${brandLogoHtml(30)}
        <div>
          <div style="font-weight:700;letter-spacing:0.14em;font-size:13px">SHARESPACE</div>
          <div style="font-size:11px;color:var(--admin-muted)">${esc(labelize(d.currentUser.role))} Console</div>
        </div>
      </div>
      ${ADMIN_SECTIONS.map(([k, lbl]) => {
        const badge = k === 'LISTINGS' ? pendingCount : k === 'DISPUTES' ? dispCount : k === 'SUPPORT' ? tickCount : 0;
        return `<button class="admin-nav-btn ${sec === k ? 'active' : ''}" data-admin-sec="${k}"><span>${lbl}</span>${badge ? `<span class="admin-badge">${badge}</span>` : ''}</button>`;
      }).join('')}
      <div style="margin-top:auto;padding-top:16px;border-top:1px solid var(--admin-border)">
        <div class="mono" style="font-size:11px;color:var(--admin-muted);padding:0 10px 8px;overflow:hidden;text-overflow:ellipsis">${esc(d.currentUser.email)}</div>
        <button class="admin-nav-btn" data-go="dashboard">← Back to marketplace</button>
      </div>
    </aside>
    <div style="display:flex;flex-direction:column;min-width:0">
      <div class="admin-topbar">
        <div><strong>${esc(ADMIN_SECTIONS.find((x) => x[0] === sec)?.[1] || sec)}</strong> <span style="color:var(--admin-muted);font-size:12px">· Control Center</span></div>
        <button class="btn btn-sm btn-outline" style="color:var(--admin-ink);border-color:var(--admin-border)" data-go="home">Exit</button>
      </div>
      <div class="admin-mobile-rail">
        ${ADMIN_SECTIONS.map(([k, lbl]) => `<button class="stage-chip ${sec === k ? 'active' : ''}" data-admin-sec="${k}">${lbl}</button>`).join('')}
      </div>
      <main class="admin-main">${body}</main>
    </div>
  </div>`;
}

function renderSimplePage() {
  const r = ui.route.name;
  const d = ui.data;
  if (r === 'categories') {
    const active = d.listings.filter((l) => l.status === 'ACTIVE');
    return `<main class="container"><h1 class="section-title serif" style="margin-bottom:18px">All 12 Categories</h1>
      <div class="grid-3">${d.categories.filter((c) => c.isActive).map((c) => `<div class="card" style="cursor:pointer" data-cat-open="${c.id}">
        <div class="row-between"><strong>${esc(c.name)}</strong><span class="mono" style="font-size:12px;color:var(--accent)">${active.filter((l) => l.categoryId === c.id).length} items</span></div>
        <p style="font-size:13px;color:var(--ink-secondary);margin:6px 0">${esc(c.description)}</p>
        <div style="font-size:11.5px;color:var(--ink-muted)">${esc(c.subcategoriesCsv)}</div>
      </div>`).join('')}</div></main>`;
  }
  if (r === 'how') {
    const steps = [
      ['01. Discover or List', 'Browse verified neighborhood listings or publish idle belongings free or with flexible hourly, daily, weekly, or monthly INR rates.'],
      ['02. Propose Structured Terms', 'Send a booking request at listed pricing or negotiate via Smart Offers. Chat messages never auto-confirm bookings.'],
      ['03. Confirm & Prevent Overlaps', 'Accepted offers lock date/hour slots automatically to prevent double booking and unlock exact handover street addresses privately.'],
      ['04. Arrange Payment Directly', 'Online card payments are disabled at launch. Settle agreed INR amounts directly via UPI or cash and log self-reported confirmation.'],
      ['05. Dual-Party Handover Checklists', 'Verify power, exterior condition, accessories, and photo evidence together at pickup and return with dual timestamps.'],
      ['06. Complete & Review', 'Once completed, both sides publish transaction-linked star ratings and written reviews.'],
    ];
    return `<main class="container" style="max-width:860px"><h1 class="section-title serif" style="margin-bottom:18px">How SHARESPACE Works</h1>
      <div class="grid-2">${steps.map(([t, s]) => `<div class="card"><strong>${t}</strong><p style="font-size:13px;color:var(--ink-secondary);margin:6px 0 0">${s}</p></div>`).join('')}</div></main>`;
  }
  if (r === 'safety' || r === 'about') {
    const items = r === 'safety' ? [
      ['Approximate Location Privacy', 'Public cards and maps show only a ~600m neighborhood zone. Exact street addresses unlock strictly for booking participants after confirmation.'],
      ['Direct Payment Honesty', 'No online Razorpay or card collection runs at launch. All direct payment records are explicitly labeled as self-reported.'],
      ['Dual-Party Handover Logs', 'Timestamped pickup and return condition checklists protect both owner and borrower.'],
      ['Evidence-Based Disputes', 'Moderators inspect locked agreements, handover logs, and chat before making any decision—zero automatic punishment.'],
    ] : [
      ['Mission', 'SHARESPACE turns idle neighborhood belongings into shared urban infrastructure starting in Pune.'],
      ['Native Android + Live Web Preview', 'Includes a complete compiled Android Jetpack Compose + Room SQLite app alongside this interactive web server on port 3000.'],
    ];
    const brandShowcase = r === 'about' ? `
      <div class="card" style="display:flex;gap:22px;align-items:center;flex-wrap:wrap;margin-bottom:16px">
        <img src="/media/brand_logo.jpg" alt="SHARESPACE official app logo" class="brand-mark-lg" referrerpolicy="no-referrer" />
        <div style="flex:1;min-width:220px">
          <div style="font-size:11px;letter-spacing:0.12em;text-transform:uppercase;color:var(--accent);font-weight:600">Official Brand Mark</div>
          <div style="font-size:18px;font-weight:700;letter-spacing:0.14em;margin:2px 0 6px">SHARESPACE</div>
          <p style="font-size:13px;color:var(--ink-secondary);margin:0 0 12px">Two interlocking architectural frames in warm limestone and emerald teal meeting around a shared courtyard window—symbolizing trusted neighborhood exchange.</p>
          <div class="row row-wrap" style="gap:12px;margin-bottom:12px">
            <span class="brand-swatch"><i style="background:#10151A"></i>#10151A</span>
            <span class="brand-swatch"><i style="background:#0E6B5D"></i>#0E6B5D</span>
            <span class="brand-swatch"><i style="background:#F7F6F3"></i>#F7F6F3</span>
            <span class="brand-swatch"><i style="background:#C9B896"></i>#C9B896</span>
          </div>
          <div class="row row-wrap" style="gap:8px">
            <a class="btn btn-sm btn-primary" href="/media/brand_logo.jpg" download="sharespace-logo.jpg">Download Logo (JPG)</a>
            <a class="btn btn-sm btn-outline" href="/favicon.svg" download="sharespace-logo.svg">Download Vector (SVG)</a>
          </div>
        </div>
      </div>` : '';
    return `<main class="container" style="max-width:820px"><h1 class="section-title serif" style="margin-bottom:18px">${r === 'safety' ? 'Safety & Trust' : 'About SHARESPACE'}</h1>
      ${brandShowcase}
      <div style="display:flex;flex-direction:column;gap:12px">${items.map(([t, s]) => `<div class="card"><strong>${t}</strong><p style="font-size:13.5px;color:var(--ink-secondary);margin:6px 0 0">${s}</p></div>`).join('')}</div></main>`;
  }
  if (r === 'my-listings') {
    const mine = d.listings.filter((l) => l.ownerId === d.currentUser.id && l.status !== 'DELETED');
    return `<main class="container" style="max-width:900px"><div class="section-head"><h1 class="section-title serif">My Listings</h1><button class="btn btn-accent" data-go="list-form">+ New item</button></div>
      <div style="display:flex;flex-direction:column;gap:12px">${mine.map((l) => `<div class="card row-between row-wrap">
        <div class="row"><div style="width:72px;height:54px;border-radius:6px;overflow:hidden">${mediaHtml(l.imageKey, l.itemName)}</div>
        <div><strong style="cursor:pointer" data-open-item="${l.id}">${esc(l.itemName)}</strong><div class="tnum" style="font-size:12.5px">${esc(primaryPrice(l))} · ${l.viewCount} views</div><span class="status-inline ${statusTone(l.status)}">${esc(labelize(l.status))}</span></div></div>
        <div class="row">
          <button class="btn btn-sm btn-outline" data-edit-listing="${l.id}">Edit</button>
          <button class="btn btn-sm btn-outline" data-owner-st="${l.id}" data-st="${l.status === 'ACTIVE' ? 'PAUSED' : 'ACTIVE'}">${l.status === 'ACTIVE' ? 'Pause' : 'Activate'}</button>
          <button class="btn btn-sm btn-danger" data-owner-st="${l.id}" data-st="DELETED">Remove</button>
        </div>
      </div>`).join('') || '<div class="card-subtle">You have not published any listings yet.</div>'}</div></main>`;
  }
  if (r === 'favorites') {
    const favs = d.listings.filter((l) => d.favoriteIds.includes(l.id) && l.status !== 'DELETED');
    return `<main class="container"><h1 class="section-title serif" style="margin-bottom:18px">Saved Favorites</h1>
      ${favs.length ? `<div class="grid-3">${favs.map(listingCardHtml).join('')}</div>` : '<div class="card-subtle">No bookmarked items yet.</div>'}</main>`;
  }
  if (r === 'notifications') {
    return `<main class="container" style="max-width:780px"><div class="section-head"><h1 class="section-title serif">Notifications</h1><button class="link-action" id="mark-all-notifs">Mark all read</button></div>
      <div style="display:flex;flex-direction:column;gap:8px">${d.notifications.map((n) => `<div class="${n.isRead ? 'card' : 'card-accent'}" style="cursor:pointer" data-notif="${n.id}" data-route="${esc(n.targetRoute)}" data-tid="${n.targetId || ''}">
        <div class="row-between"><strong>${esc(n.title)}</strong><span style="font-size:11px;color:var(--ink-muted)">${fmtRel(n.createdAt)}</span></div>
        <div style="font-size:13px;color:var(--ink-secondary)">${esc(n.body)}</div>
      </div>`).join('') || '<div class="card-subtle">All caught up.</div>'}</div></main>`;
  }
  if (r === 'reviews') {
    const uid = d.currentUser.id;
    const list = d.reviews.filter((x) => ui.reviewsTab === 0 ? x.revieweeId === uid : x.reviewerId === uid);
    return `<main class="container" style="max-width:780px"><h1 class="section-title serif" style="margin-bottom:14px">Ratings & Reviews</h1>
      <div class="segmented" style="margin-bottom:16px"><button class="seg-btn ${ui.reviewsTab === 0 ? 'active' : ''}" data-rev-tab="0">Received</button><button class="seg-btn ${ui.reviewsTab === 1 ? 'active' : ''}" data-rev-tab="1">Given</button></div>
      <div style="display:flex;flex-direction:column;gap:10px">${list.map((rev) => `<div class="card"><div class="row-between"><strong>${esc(rev.reviewerName)}</strong><span class="tnum"><span style="color:var(--brass)">★</span> ${rev.rating}.0</span></div><p style="font-size:13px;color:var(--ink-secondary);margin:6px 0">${esc(rev.comment)}</p><div style="font-size:11px;color:var(--ink-muted)">${fmtDateFull(rev.createdAt)}</div></div>`).join('') || '<div class="card-subtle">No reviews yet.</div>'}</div></main>`;
  }
  if (r === 'profile') {
    const p = userById(ui.route.userId || d.currentUser?.id);
    if (!p) return '<main class="container"><div class="card-subtle">Profile not found.</div></main>';
    const items = d.listings.filter((l) => l.ownerId === p.id && l.status === 'ACTIVE');
    return `<main class="container" style="max-width:920px"><div class="card" style="margin-bottom:20px">
      <div class="row"><div class="avatar" style="width:60px;height:60px;font-size:18px">${esc(p.avatarInitials)}</div>
      <div><h1 style="margin:0">${esc(p.name)}</h1><div style="font-size:13px;color:var(--ink-muted)">${esc(p.approxLocation)}, ${esc(p.city)} · Member since ${fmtDateFull(p.memberSince)}</div>
      <div style="font-size:12px;color:${p.emailVerified ? 'var(--success)' : 'var(--ink-muted)'}">${p.emailVerified ? 'Email verified (local)' : 'Email unverified'} · Identity KYC not active</div></div></div>
      ${p.bio ? `<p style="margin:12px 0 0;color:var(--ink-secondary)">${esc(p.bio)}</p>` : ''}
    </div><h2 style="font-size:19px">Active listings (${items.length})</h2><div class="grid-3">${items.map(listingCardHtml).join('')}</div></main>`;
  }
  if (r === 'settings') {
    const u = d.currentUser;
    return `<main class="container" style="max-width:680px"><h1 class="section-title serif" style="margin-bottom:16px">Account Settings</h1>
      <div class="card" style="margin-bottom:14px">
        <div class="row-between"><div><strong>${esc(u.email)}</strong><div style="font-size:12px;color:var(--ink-muted)">Role: ${esc(labelize(u.role))} · ${u.emailVerified ? 'Email verified (local)' : 'Email unverified'}</div></div>
        ${!u.emailVerified ? `<button class="btn btn-sm btn-outline" id="verify-email-btn">Verify locally</button>` : ''}</div>
      </div>
      <div class="card" style="margin-bottom:14px">
        <div class="kv"><span>Dark mode</span><input type="checkbox" id="set-dark" ${ui.darkMode ? 'checked' : ''}/></div>
        <div class="kv"><span>Reduced motion</span><input type="checkbox" id="set-motion" ${ui.reducedMotion ? 'checked' : ''}/></div>
        <div class="kv"><span>Static 2D hero preview</span><input type="checkbox" id="set-static3d" ${ui.static3D ? 'checked' : ''}/></div>
      </div>
      <form id="pw-form" class="card">
        <h3 style="margin:0 0 10px;font-size:15px">Change password</h3>
        <div class="field"><label>Current password</label><input class="input" type="password" name="current" required/></div>
        <div class="field"><label>New password (8+ chars, letters & number)</label><input class="input" type="password" name="next" required/></div>
        <button type="submit" class="btn btn-primary">Update password</button>
      </form>
    </main>`;
  }
  return renderHome();
}

// ── Modals ──────────────────────────────────────────────────────────────────────────────────────

function openModal(html) {
  $modal.innerHTML = `<div class="modal-backdrop" id="modal-bg"><div class="modal-card">${html}</div></div>`;
  document.getElementById('modal-bg').addEventListener('click', (e) => {
    if (e.target.id === 'modal-bg') closeModal();
  });
}

function closeModal() { $modal.innerHTML = ''; }

// ── Master Render & Event Wiring ────────────────────────────────────────────────────────────────

function render() {
  document.documentElement.dataset.theme = ui.darkMode ? 'dark' : 'light';
  if (!ui.data) {
    $app.innerHTML = '<div style="padding:80px;text-align:center;color:var(--ink-muted)">Loading SHARESPACE…</div>';
    return;
  }
  const r = ui.route.name;
  if (r === 'admin') {
    $app.innerHTML = renderAdmin();
  } else if (r === 'auth') {
    $app.innerHTML = renderAuth();
  } else {
    const main =
      r === 'home' ? renderHome() :
      r === 'discover' ? renderDiscover() :
      r === 'item' ? renderItemDetail(ui.route.id) :
      r === 'list-form' ? renderListingForm(ui.route.editingId) :
      r === 'bookings' ? renderBookings() :
      r === 'booking-detail' ? renderBookingDetail(ui.route.id) :
      r === 'negotiation' ? renderNegotiation(ui.route.id) :
      r === 'dashboard' ? renderDashboard() :
      r === 'help' ? renderHelp() :
      r === 'chat' ? renderChat() :
      renderSimplePage();
    $app.innerHTML = headerHtml() + main + footerHtml();
  }
  wireEvents();
}

function wireEvents() {
  // Generic nav
  $app.querySelectorAll('[data-go]').forEach((el) => el.addEventListener('click', (e) => {
    e.preventDefault();
    const target = el.dataset.go;
    if (target === 'discover-free') return go('discover', { freeOnly: true, catId: null });
    go(target, { mode: el.dataset.mode, tab: el.dataset.tab != null ? Number(el.dataset.tab) : undefined });
  }));
  $app.querySelectorAll('[data-open-item]').forEach((el) => el.addEventListener('click', () => go('item', { id: Number(el.dataset.openItem) })));
  $app.querySelectorAll('[data-open-profile]').forEach((el) => el.addEventListener('click', () => go('profile', { userId: Number(el.dataset.openProfile) })));
  $app.querySelectorAll('[data-open-booking]').forEach((el) => el.addEventListener('click', () => go('booking-detail', { id: Number(el.dataset.openBooking) })));
  $app.querySelectorAll('[data-open-neg]').forEach((el) => el.addEventListener('click', (e) => { e.stopPropagation(); go('negotiation', { id: Number(el.dataset.openNeg) }); }));
  $app.querySelectorAll('[data-edit-listing]').forEach((el) => el.addEventListener('click', () => go('list-form', { editingId: Number(el.dataset.editListing) })));
  $app.querySelectorAll('[data-cat-open]').forEach((el) => el.addEventListener('click', () => go('discover', { catId: Number(el.dataset.catOpen), freeOnly: false })));

  // Favorites
  $app.querySelectorAll('[data-fav]').forEach((el) => el.addEventListener('click', async (e) => {
    e.stopPropagation();
    if (!ui.data.currentUser) return go('auth', { mode: 'LOGIN' });
    try {
      const r = await api('/api/favorites/toggle', { method: 'POST', body: JSON.stringify({ listingId: Number(el.dataset.fav) }) });
      toast(r.added ? 'Saved to Favorites.' : 'Removed from Favorites.');
      render();
    } catch (err) { toast(err.message); }
  }));

  // Theme toggle
  document.getElementById('toggle-theme')?.addEventListener('click', () => { ui.darkMode = !ui.darkMode; render(); });

  // Hero 3D stage drag-to-tilt
  document.getElementById('toggle-3d')?.addEventListener('click', () => { ui.static3D = !ui.static3D; render(); });
  $app.querySelectorAll('[data-hero-idx]').forEach((el) => el.addEventListener('click', () => { ui.heroIdx = Number(el.dataset.heroIdx); render(); }));
  const stage = document.getElementById('hero-stage');
  const card = document.getElementById('hero-card');
  if (stage && card && !ui.static3D) {
    let dragging = false; let sx = 0; let sy = 0;
    stage.addEventListener('pointerdown', (e) => { dragging = true; sx = e.clientX; sy = e.clientY; card.classList.remove('breathing'); });
    window.addEventListener('pointermove', (e) => {
      if (!dragging) return;
      ui.heroTiltY = Math.max(-24, Math.min(24, (e.clientX - sx) * 0.18));
      ui.heroTiltX = Math.max(-18, Math.min(18, -(e.clientY - sy) * 0.15));
      card.style.transform = `rotateX(${ui.heroTiltX}deg) rotateY(${ui.heroTiltY}deg)`;
    });
    window.addEventListener('pointerup', () => { dragging = false; });
  }

  // Home tabs & FAQ accordion
  $app.querySelectorAll('[data-ben-tab]').forEach((el) => el.addEventListener('click', () => { ui.benefitTab = Number(el.dataset.benTab); render(); }));
  $app.querySelectorAll('[data-faq]').forEach((el) => el.addEventListener('click', () => {
    const id = Number(el.dataset.faq);
    ui.faqExpanded = ui.faqExpanded === id ? null : id;
    render();
  }));

  // Discover controls
  document.getElementById('discover-search')?.addEventListener('input', (e) => { ui.q = e.target.value; ui.smartExplain = ''; });
  document.getElementById('discover-search')?.addEventListener('keydown', (e) => { if (e.key === 'Enter') render(); });
  document.getElementById('smart-search-btn')?.addEventListener('click', () => {
    const raw = document.getElementById('discover-search').value;
    const p = parseNaturalSearch(raw);
    ui.q = p.keywords; ui.catId = p.catId; ui.freeOnly = p.freeOnly; ui.unitFilter = p.unit; ui.maxPrice = p.maxPrice; ui.areaFilter = p.area; ui.smartExplain = p.explanation;
    render();
  });
  const resetFn = () => { ui.q = ''; ui.catId = null; ui.freeOnly = false; ui.availOnly = false; ui.unitFilter = ''; ui.conditionFilter = ''; ui.areaFilter = ''; ui.maxPrice = 20000; ui.smartExplain = ''; render(); };
  document.getElementById('reset-filters')?.addEventListener('click', resetFn);
  document.getElementById('reset-filters-empty')?.addEventListener('click', resetFn);
  document.getElementById('toggle-free')?.addEventListener('click', () => { ui.freeOnly = !ui.freeOnly; render(); });
  document.getElementById('toggle-avail')?.addEventListener('click', () => { ui.availOnly = !ui.availOnly; render(); });
  document.getElementById('toggle-discover-map')?.addEventListener('click', () => { ui.showMap = !ui.showMap; render(); });
  $app.querySelectorAll('[data-filter-cat]').forEach((el) => el.addEventListener('click', () => { ui.catId = el.dataset.filterCat ? Number(el.dataset.filterCat) : null; render(); }));
  document.getElementById('sort-select')?.addEventListener('change', (e) => { ui.sortBy = e.target.value; render(); });
  document.getElementById('filter-unit')?.addEventListener('change', (e) => { ui.unitFilter = e.target.value; render(); });
  document.getElementById('filter-cond')?.addEventListener('change', (e) => { ui.conditionFilter = e.target.value; render(); });
  document.getElementById('filter-area')?.addEventListener('change', (e) => { ui.areaFilter = e.target.value; render(); });
  document.getElementById('filter-max')?.addEventListener('change', (e) => { ui.maxPrice = Number(e.target.value); render(); });

  // Item Detail
  $app.querySelectorAll('[data-d-unit]').forEach((el) => el.addEventListener('click', () => { ui.detailUnit = el.dataset.dUnit; render(); checkDetailConflict(ui.route.id); }));
  $app.querySelectorAll('[data-d-day]').forEach((el) => el.addEventListener('click', () => { ui.detailDayOffset = Number(el.dataset.dDay); render(); checkDetailConflict(ui.route.id); }));
  $app.querySelectorAll('[data-d-hour]').forEach((el) => el.addEventListener('click', () => { ui.detailHour = Number(el.dataset.dHour); render(); checkDetailConflict(ui.route.id); }));
  document.getElementById('qty-minus')?.addEventListener('click', () => { if (ui.detailQty > 1) { ui.detailQty--; render(); checkDetailConflict(ui.route.id); } });
  document.getElementById('qty-plus')?.addEventListener('click', () => { if (ui.detailQty < 60) { ui.detailQty++; render(); checkDetailConflict(ui.route.id); } });
  document.getElementById('detail-delivery')?.addEventListener('change', (e) => { ui.detailDelivery = e.target.value; render(); });
  document.getElementById('msg-owner-btn')?.addEventListener('click', (e) => {
    const pid = Number(e.target.dataset.peer); const lid = Number(e.target.dataset.lid);
    if (!ui.data.currentUser) return go('auth', { mode: 'LOGIN' });
    const lo = Math.min(ui.data.currentUser.id, pid); const hi = Math.max(ui.data.currentUser.id, pid);
    go('chat', { threadKey: `listing_${lid}_u${lo}_u${hi}`, peerId: pid, listingId: lid, bookingId: null });
  });
  document.getElementById('report-listing-btn')?.addEventListener('click', (e) => {
    if (!ui.data.currentUser) return go('auth', { mode: 'LOGIN' });
    const lid = Number(e.target.dataset.lid);
    openModal(`<h3 style="margin:0 0 10px">Report listing</h3>
      <form id="rep-form"><div class="field"><label>Reason</label><textarea class="textarea" name="reason" required minlength="5"></textarea></div>
      <div class="row" style="justify-content:flex-end"><button type="button" class="btn btn-outline" id="m-close">Cancel</button><button type="submit" class="btn btn-danger">Submit report</button></div></form>`);
    document.getElementById('m-close').onclick = closeModal;
    document.getElementById('rep-form').onsubmit = async (ev) => {
      ev.preventDefault();
      try {
        await api('/api/reports/create', { method: 'POST', body: JSON.stringify({ targetType: 'LISTING', targetId: lid, reason: ev.target.reason.value }) });
        closeModal(); toast('Report logged for moderator review.');
      } catch (err) { toast(err.message); }
    };
  });
  document.getElementById('open-request-modal')?.addEventListener('click', () => {
    if (!ui.data.currentUser) return go('auth', { mode: 'LOGIN' });
    const l = listingById(ui.route.id);
    const isFree = l.sharingType === 'FREE';
    const base = isFree ? 0 : priceFor(l, ui.detailUnit) * ui.detailQty;
    openModal(`<h3 style="margin:0 0 6px">${isFree ? 'Request Free Share' : 'Send Rental Request / Smart Offer'}</h3>
      <p style="font-size:12.5px;color:var(--ink-muted);margin:0 0 12px">${esc(l.itemName)} · ${ui.detailQty} ${UNIT_META[ui.detailUnit].short}(s)</p>
      <form id="req-form">
        ${!isFree ? `<div class="field"><label>Proposed rental total (₹ — leave as ${inr(base)} for listed rate)</label><input class="input" type="number" min="0" name="proposedPrice" value="${base}"/></div>` : ''}
        <div class="field"><label>Preferred pickup note</label><input class="input" name="pickup" value="${esc(l.approxLocation)}"/></div>
        <div class="field"><label>Special requirements / message</label><textarea class="textarea" name="notes" placeholder="Pickup time preference, intended use..."></textarea></div>
        <div class="row" style="justify-content:flex-end"><button type="button" class="btn btn-outline" id="m-close">Cancel</button><button type="submit" class="btn btn-accent">Send Request</button></div>
      </form>`);
    document.getElementById('m-close').onclick = closeModal;
    document.getElementById('req-form').onsubmit = async (ev) => {
      ev.preventDefault();
      try {
        const startMillis = computeStartMillis(ui.detailDayOffset, ui.detailUnit === 'HOURLY' ? ui.detailHour : 10);
        const r = await api('/api/bookings/request', {
          method: 'POST',
          body: JSON.stringify({
            listingId: l.id, unit: ui.detailUnit, quantity: ui.detailQty, startMillis,
            proposedPrice: isFree ? 0 : Number(ev.target.proposedPrice.value),
            deliveryMode: ui.detailDelivery, pickupLocation: ev.target.pickup.value,
            returnLocation: ev.target.pickup.value, specialRequirements: ev.target.notes.value,
          }),
        });
        closeModal(); toast('Rental request sent.'); go('booking-detail', { id: r.id });
      } catch (err) { toast(err.message); }
    };
  });

  // Listing Form
  $app.querySelectorAll('[data-preset]').forEach((el) => el.addEventListener('click', () => {
    document.getElementById('lf-img-key').value = el.dataset.preset;
    document.getElementById('lf-preview').innerHTML = mediaHtml(el.dataset.preset, 'Preview');
    $app.querySelectorAll('[data-preset]').forEach((c) => c.classList.toggle('active', c === el));
  }));
  document.getElementById('lf-file')?.addEventListener('change', (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      document.getElementById('lf-img-key').value = reader.result;
      document.getElementById('lf-preview').innerHTML = mediaHtml(reader.result, 'Uploaded');
    };
    reader.readAsDataURL(file);
  });
  document.getElementById('ai-suggest-cat')?.addEventListener('click', () => {
    const c = suggestCategory(`${document.getElementById('lf-name').value} ${document.getElementById('lf-desc').value}`);
    const hint = document.getElementById('lf-hint');
    if (c) {
      document.getElementById('lf-cat').value = c.id;
      document.getElementById('lf-sub').value = c.subcategoriesCsv.split(',')[0].trim();
      hint.textContent = `Suggested category: ${c.name}`;
    } else hint.textContent = 'Enter an item name (e.g. DSLR, Drill, Guitar, Tent) first.';
  });
  document.getElementById('ai-draft-desc')?.addEventListener('click', () => {
    const nm = document.getElementById('lf-name').value.trim() || 'this resource';
    const cond = CONDITION_LABELS[document.getElementById('lf-cond').value] || 'Excellent';
    const mode = document.getElementById('lf-mode').value;
    document.getElementById('lf-desc').value = `${cond}-condition ${nm}. Cleaned, tested before every handover, and ready for immediate use. ${mode === 'FREE' ? 'Shared free with verified local neighbors.' : 'Available for flexible INR rental with handover checklist verification.'}`;
    if (!document.getElementById('lf-rules').value.trim()) {
      document.getElementById('lf-rules').value = 'Handle with normal care, inspect accessories together at pickup, and return on time.';
    }
    document.getElementById('lf-hint').textContent = 'Drafted description and standard handover rules.';
  });
  document.getElementById('ai-rec-price')?.addEventListener('click', () => {
    const cid = Number(document.getElementById('lf-cat').value);
    const peers = ui.data.listings.filter((l) => l.categoryId === cid && l.sharingType === 'PAID' && l.priceDaily > 0).map((l) => l.priceDaily).sort((a, b) => a - b);
    const base = peers.length ? peers[Math.floor(peers.length / 2)] : 400;
    document.getElementById('lf-pd').value = base;
    document.getElementById('lf-ph').value = Math.round((base * 0.28) / 10) * 10;
    document.getElementById('lf-pw').value = Math.round((base * 4.6) / 50) * 50;
    document.getElementById('lf-pm').value = Math.round((base * 14) / 100) * 100;
    document.getElementById('lf-dep').value = Math.round((base * 3.2) / 100) * 100;
    document.getElementById('lf-hint').textContent = peers.length ? `Based on median of ${peers.length} active paid listing(s) in this category (${inr(base)}/day).` : `Pune baseline (${inr(base)}/day).`;
  });
  document.getElementById('listing-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const f = new FormData(e.target);
    try {
      const r = await api('/api/listings/save', {
        method: 'POST',
        body: JSON.stringify({
          id: Number(f.get('id')) || 0,
          imageKey: f.get('imageKey'), itemName: f.get('itemName'), brand: f.get('brand'),
          description: f.get('description'), categoryId: Number(f.get('categoryId')),
          subcategory: f.get('subcategory'), condition: f.get('condition'),
          sharingType: f.get('sharingType'),
          supportsHourly: f.has('supportsHourly'), supportsDaily: f.has('supportsDaily'),
          supportsWeekly: f.has('supportsWeekly'), supportsMonthly: f.has('supportsMonthly'),
          priceHourly: Number(f.get('priceHourly')) || 0, priceDaily: Number(f.get('priceDaily')) || 0,
          priceWeekly: Number(f.get('priceWeekly')) || 0, priceMonthly: Number(f.get('priceMonthly')) || 0,
          securityDeposit: Number(f.get('securityDeposit')) || 0,
          city: f.get('city'), approxLocation: f.get('approxLocation'),
          exactPickupAddress: f.get('exactPickupAddress'), exactReturnAddress: f.get('exactReturnAddress'),
          deliveryAvailable: f.has('deliveryAvailable'), deliveryCharge: Number(f.get('deliveryCharge')) || 0,
          isAvailableNow: f.has('isAvailableNow'), usageRules: f.get('usageRules'),
          additionalInstructions: f.get('additionalInstructions'),
        }),
      });
      toast('Listing saved.'); go('item', { id: r.id });
    } catch (err) { toast(err.message); }
  });

  // Bookings & detail
  $app.querySelectorAll('[data-bk-tab]').forEach((el) => el.addEventListener('click', () => { ui.bookingsTab = Number(el.dataset.bkTab); render(); }));
  document.getElementById('toggle-lifecycle')?.addEventListener('click', () => { ui.lifecycleExpanded = !ui.lifecycleExpanded; render(); });
  $app.querySelectorAll('[data-bk-advance]').forEach((el) => el.addEventListener('click', async () => {
    try {
      await api('/api/bookings/status', { method: 'POST', body: JSON.stringify({ bookingId: Number(el.dataset.bkAdvance), status: el.dataset.st }) });
      toast(`Booking updated to ${labelize(el.dataset.st)}.`); render();
    } catch (err) { toast(err.message); }
  }));
  document.getElementById('btn-cancel-bk')?.addEventListener('click', (e) => {
    const bid = Number(e.target.dataset.bid);
    openModal(`<h3 style="margin:0 0 10px">Cancel booking</h3><form id="c-form"><div class="field"><label>Reason</label><input class="input" name="reason" required/></div>
      <div class="row" style="justify-content:flex-end"><button type="button" class="btn btn-outline" id="m-close">Keep</button><button type="submit" class="btn btn-danger">Confirm cancel</button></div></form>`);
    document.getElementById('m-close').onclick = closeModal;
    document.getElementById('c-form').onsubmit = async (ev) => {
      ev.preventDefault();
      await api('/api/bookings/status', { method: 'POST', body: JSON.stringify({ bookingId: bid, status: 'CANCELLED', reason: ev.target.reason.value }) });
      closeModal(); toast('Booking cancelled.'); render();
    };
  });
  document.getElementById('btn-pay-modal')?.addEventListener('click', (e) => {
    const bid = Number(e.target.dataset.bid);
    const b = ui.data.bookings.find((x) => x.id === bid);
    openModal(`<h3 style="margin:0 0 6px">Log direct payment (self-reported)</h3>
      <p style="font-size:12px;color:var(--ink-muted)">No money is collected by SHARESPACE. Update status to record direct UPI/cash exchange.</p>
      <form id="p-form">
        <div class="field"><label>Payment status</label><select class="select" name="paymentStatus">
          ${['AWAITING_PAYMENT', 'PAYMENT_ARRANGED_DIRECTLY', 'PAID_MANUALLY_CONFIRMED', 'REFUNDED', 'PAYMENT_DISPUTED'].map((k) => `<option value="${k}" ${b.paymentStatus === k ? 'selected' : ''}>${PAYMENT_LABELS[k]}</option>`).join('')}
        </select></div>
        <div class="field"><label>Deposit status</label><select class="select" name="depositStatus">
          ${['NONE', 'HELD_DIRECTLY', 'RETURNED', 'DISPUTED'].map((k) => `<option value="${k}" ${b.depositStatus === k ? 'selected' : ''}>${labelize(k)}</option>`).join('')}
        </select></div>
        <div class="field"><label>Reference note</label><input class="input" name="note" value="${esc(b.paymentNote)}"/></div>
        <div class="row" style="justify-content:flex-end"><button type="button" class="btn btn-outline" id="m-close">Cancel</button><button type="submit" class="btn btn-accent">Save status</button></div>
      </form>`);
    document.getElementById('m-close').onclick = closeModal;
    document.getElementById('p-form').onsubmit = async (ev) => {
      ev.preventDefault();
      await api('/api/bookings/payment', { method: 'POST', body: JSON.stringify({ bookingId: bid, paymentStatus: ev.target.paymentStatus.value, depositStatus: ev.target.depositStatus.value, note: ev.target.note.value }) });
      closeModal(); toast('Direct payment log saved.'); render();
    };
  });
  $app.querySelectorAll('[data-handover]').forEach((el) => el.addEventListener('click', () => {
    const bid = Number(el.dataset.handover); const phase = el.dataset.phase;
    const ex = ui.data.handovers.find((h) => h.bookingId === bid && h.phase === phase);
    openModal(`<h3 style="margin:0 0 10px">${labelize(phase)} Condition Checklist</h3>
      <form id="h-form">
        <label class="row" style="margin-bottom:8px"><input type="checkbox" name="powerOk" ${ex?.powerAndFunctionOk ? 'checked' : ''}/> Power & working function verified</label>
        <label class="row" style="margin-bottom:8px"><input type="checkbox" name="exteriorOk" ${ex?.exteriorCleanOk ? 'checked' : ''}/> Exterior clean & undamaged</label>
        <label class="row" style="margin-bottom:8px"><input type="checkbox" name="accessoriesOk" ${ex?.accessoriesCompleteOk ? 'checked' : ''}/> All listed accessories included</label>
        <label class="row" style="margin-bottom:12px"><input type="checkbox" name="idVerified" ${ex?.serialOrIdentityVerified ? 'checked' : ''}/> Serial number / member identity checked</label>
        <div class="field"><label>Condition notes</label><textarea class="textarea" name="notes">${esc(ex?.conditionNotes || '')}</textarea></div>
        <div class="row" style="justify-content:flex-end">
          <button type="button" class="btn btn-outline" id="m-close">Cancel</button>
          <button type="button" class="btn btn-outline" id="h-draft">Save draft</button>
          <button type="submit" class="btn btn-accent">Confirm with timestamp</button>
        </div>
      </form>`);
    document.getElementById('m-close').onclick = closeModal;
    const submitH = async (confirmNow) => {
      const f = new FormData(document.getElementById('h-form'));
      await api('/api/bookings/handover', { method: 'POST', body: JSON.stringify({ bookingId: bid, phase, powerOk: f.has('powerOk'), exteriorOk: f.has('exteriorOk'), accessoriesOk: f.has('accessoriesOk'), idVerified: f.has('idVerified'), notes: f.get('notes'), confirmNow }) });
      closeModal(); toast(confirmNow ? `${labelize(phase)} checklist confirmed.` : 'Draft saved.'); render();
    };
    document.getElementById('h-draft').onclick = () => submitH(false);
    document.getElementById('h-form').onsubmit = (ev) => { ev.preventDefault(); submitH(true); };
  }));
  document.getElementById('btn-dispute-modal')?.addEventListener('click', (e) => {
    const bid = Number(e.target.dataset.bid);
    openModal(`<h3 style="margin:0 0 8px">Open evidence-based dispute</h3><form id="d-form">
      <div class="field"><label>Category</label><select class="select" name="category">${DISPUTE_CATS.map(([k, v]) => `<option value="${k}">${v}</option>`).join('')}</select></div>
      <div class="field"><label>What happened?</label><textarea class="textarea" name="description" required minlength="10"></textarea></div>
      <div class="field"><label>Evidence notes (separate with |)</label><input class="input" name="evidence" placeholder="e.g. Pickup photo | Return count"/></div>
      <div class="row" style="justify-content:flex-end"><button type="button" class="btn btn-outline" id="m-close">Cancel</button><button type="submit" class="btn btn-danger">Submit dispute</button></div>
    </form>`);
    document.getElementById('m-close').onclick = closeModal;
    document.getElementById('d-form').onsubmit = async (ev) => {
      ev.preventDefault();
      await api('/api/disputes/create', { method: 'POST', body: JSON.stringify({ bookingId: bid, category: ev.target.category.value, description: ev.target.description.value, evidence: ev.target.evidence.value }) });
      closeModal(); toast('Dispute submitted for moderator review.'); render();
    };
  });
  document.getElementById('btn-review-bk')?.addEventListener('click', (e) => {
    const bid = Number(e.target.dataset.bid);
    openModal(`<h3 style="margin:0 0 8px">Leave transaction-linked review</h3><form id="rv-form">
      <div class="field"><label>Rating (1–5)</label><select class="select" name="rating"><option value="5">5 — Excellent</option><option value="4">4 — Good</option><option value="3">3 — Fair</option><option value="2">2 — Poor</option><option value="1">1 — Issue</option></select></div>
      <div class="field"><label>Review</label><textarea class="textarea" name="comment" required minlength="5"></textarea></div>
      <div class="row" style="justify-content:flex-end"><button type="button" class="btn btn-outline" id="m-close">Cancel</button><button type="submit" class="btn btn-accent">Publish</button></div>
    </form>`);
    document.getElementById('m-close').onclick = closeModal;
    document.getElementById('rv-form').onsubmit = async (ev) => {
      ev.preventDefault();
      await api('/api/reviews/submit', { method: 'POST', body: JSON.stringify({ bookingId: bid, rating: Number(ev.target.rating.value), comment: ev.target.comment.value }) });
      closeModal(); toast('Review published.'); render();
    };
  });
  $app.querySelectorAll('[data-open-chat-bk]').forEach((el) => el.addEventListener('click', () => {
    go('chat', { threadKey: `booking_${el.dataset.openChatBk}`, peerId: Number(el.dataset.peer), listingId: Number(el.dataset.lid), bookingId: Number(el.dataset.openChatBk) });
  }));

  // Negotiation
  $app.querySelectorAll('[data-accept-offer]').forEach((el) => el.addEventListener('click', async () => {
    try { await api('/api/offers/accept', { method: 'POST', body: JSON.stringify({ offerId: Number(el.dataset.acceptOffer) }) }); toast('Offer accepted! Booking confirmed.'); render(); }
    catch (err) { toast(err.message); }
  }));
  $app.querySelectorAll('[data-reject-offer]').forEach((el) => el.addEventListener('click', async () => {
    try { await api('/api/offers/reject', { method: 'POST', body: JSON.stringify({ offerId: Number(el.dataset.rejectOffer), reason: 'Declined in negotiation room' }) }); toast('Offer declined.'); render(); }
    catch (err) { toast(err.message); }
  }));
  document.getElementById('prefill-neg')?.addEventListener('click', (e) => {
    const p = document.getElementById('cf-price'); if (p) p.value = e.target.dataset.price;
    document.getElementById('cf-note').value = e.target.dataset.msg;
    toast('Draft prefilled — tap Send Counteroffer when ready.');
  });
  document.getElementById('counter-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const f = new FormData(e.target);
    const bid = Number(e.target.dataset.bid);
    const b = ui.data.bookings.find((x) => x.id === bid);
    try {
      await api('/api/offers/counter', { method: 'POST', body: JSON.stringify({
        bookingId: bid, unit: f.get('unit'), quantity: Number(f.get('quantity')),
        price: Number(f.get('price') || 0), deliveryCharge: Number(f.get('deliveryCharge') || 0),
        startMillis: b.startMillis + Number(f.get('dayShift') || 0) * DAY_MS,
        deliveryMode: f.get('deliveryMode'), pickupLocation: f.get('pickup'), returnLocation: f.get('ret'), note: f.get('note'),
      }) });
      toast('Counteroffer sent.'); render();
    } catch (err) { toast(err.message); }
  });

  // Auth
  $app.querySelectorAll('[data-auth-mode]').forEach((el) => el.addEventListener('click', () => { ui.authMode = el.dataset.authMode; ui.resetIssuedCode = null; render(); }));
  document.getElementById('auth-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const f = new FormData(e.target);
    const errEl = document.getElementById('auth-err');
    errEl.innerHTML = '';
    try {
      if (ui.authMode === 'LOGIN') {
        await api('/api/auth/login', { method: 'POST', body: JSON.stringify({ email: f.get('email'), password: f.get('password') }) });
        toast(`Signed in as ${ui.data.currentUser.name}.`);
        go(isAdmin() ? 'dashboard' : 'home');
      } else if (ui.authMode === 'REGISTER') {
        if (f.get('password') !== f.get('confirm')) throw new Error('Passwords do not match.');
        await api('/api/auth/register', { method: 'POST', body: JSON.stringify({ name: f.get('name'), email: f.get('email'), password: f.get('password'), city: f.get('city'), area: f.get('area') }) });
        toast('Welcome to SHARESPACE!'); go('dashboard');
      } else if (ui.authMode === 'CLAIM_ADMIN') {
        if (f.get('password') !== f.get('confirm')) throw new Error('Passwords do not match.');
        await api('/api/auth/claim-super-admin', { method: 'POST', body: JSON.stringify({ name: f.get('name'), email: f.get('email'), password: f.get('password'), city: f.get('city') }) });
        toast('Super Admin initialized. Bootstrap is now locked.'); go('admin', { section: 'OVERVIEW' });
      } else if (ui.authMode === 'RESET') {
        if (!ui.resetIssuedCode) {
          const r = await api('/api/auth/request-reset', { method: 'POST', body: JSON.stringify({ email: f.get('email') }) });
          ui.resetIssuedCode = r.code; render();
        } else {
          await api('/api/auth/complete-reset', { method: 'POST', body: JSON.stringify({ email: f.get('email'), code: f.get('code'), newPassword: f.get('newPassword') }) });
          ui.resetIssuedCode = null; ui.authMode = 'LOGIN'; toast('Password updated. Please sign in.'); render();
        }
      }
    } catch (err) {
      errEl.innerHTML = `<div class="notice notice-danger" style="margin-bottom:10px">${esc(err.message)}</div>`;
    }
  });
  document.getElementById('logout-btn')?.addEventListener('click', async () => {
    await api('/api/auth/logout', { method: 'POST' });
    ui.token = null; toast('Signed out safely.'); go('home');
  });

  // My listings, notifications, reviews, settings
  $app.querySelectorAll('[data-owner-st]').forEach((el) => el.addEventListener('click', async () => {
    await api('/api/listings/owner-status', { method: 'POST', body: JSON.stringify({ listingId: Number(el.dataset.ownerSt), status: el.dataset.st }) });
    toast(`Listing marked ${labelize(el.dataset.st)}.`); render();
  }));
  document.getElementById('mark-all-notifs')?.addEventListener('click', async () => {
    await api('/api/notifications/read', { method: 'POST', body: JSON.stringify({ all: true }) }); render();
  });
  $app.querySelectorAll('[data-notif]').forEach((el) => el.addEventListener('click', async () => {
    await api('/api/notifications/read', { method: 'POST', body: JSON.stringify({ id: Number(el.dataset.notif) }) });
    const rt = el.dataset.route; const tid = Number(el.dataset.tid);
    if (rt === 'BOOKING_DETAIL' && tid) go('booking-detail', { id: tid });
    else if (rt === 'NEGOTIATION' && tid) go('negotiation', { id: tid });
    else if (rt === 'CHAT') go('chat');
    else if (rt === 'SUPPORT') go('help', { tab: 1, ticketId: tid || null });
    else render();
  }));
  $app.querySelectorAll('[data-rev-tab]').forEach((el) => el.addEventListener('click', () => { ui.reviewsTab = Number(el.dataset.revTab); render(); }));
  document.getElementById('verify-email-btn')?.addEventListener('click', async () => {
    await api('/api/profile/verify-email', { method: 'POST' }); toast('Email marked verified (local status).'); render();
  });
  document.getElementById('set-dark')?.addEventListener('change', (e) => { ui.darkMode = e.target.checked; render(); });
  document.getElementById('set-motion')?.addEventListener('change', (e) => { ui.reducedMotion = e.target.checked; render(); });
  document.getElementById('set-static3d')?.addEventListener('change', (e) => { ui.static3D = e.target.checked; render(); });
  document.getElementById('pw-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await api('/api/profile/change-password', { method: 'POST', body: JSON.stringify({ current: e.target.current.value, next: e.target.next.value }) });
      e.target.reset(); toast('Password updated.');
    } catch (err) { toast(err.message); }
  });

  // Help & Support
  $app.querySelectorAll('[data-help-tab]').forEach((el) => el.addEventListener('click', () => { ui.helpTab = Number(el.dataset.helpTab); render(); }));
  $app.querySelectorAll('[data-help-topic]').forEach((el) => el.addEventListener('click', () => { ui.helpTopic = el.dataset.helpTopic; render(); }));
  document.getElementById('help-search')?.addEventListener('input', (e) => { ui.helpQuery = e.target.value; render(); });
  $app.querySelectorAll('[data-open-ticket]').forEach((el) => el.addEventListener('click', () => { ui.activeTicketId = Number(el.dataset.openTicket); render(); }));
  document.getElementById('close-ticket-detail')?.addEventListener('click', () => { ui.activeTicketId = null; render(); });
  document.getElementById('btn-new-ticket')?.addEventListener('click', () => {
    openModal(`<h3 style="margin:0 0 10px">Create support ticket</h3><form id="nt-form">
      <div class="field"><label>Subject</label><input class="input" name="subject" required minlength="3"/></div>
      <div class="grid-2"><div class="field"><label>Topic</label><select class="select" name="category">${HELP_TOPICS.slice(1).map((t) => `<option>${esc(t)}</option>`).join('')}</select></div>
      <div class="field"><label>Priority</label><select class="select" name="priority"><option>LOW</option><option selected>MEDIUM</option><option>HIGH</option><option>URGENT</option></select></div></div>
      <div class="field"><label>Description</label><textarea class="textarea" name="description" required minlength="10"></textarea></div>
      <div class="row" style="justify-content:flex-end"><button type="button" class="btn btn-outline" id="m-close">Cancel</button><button type="submit" class="btn btn-accent">Submit</button></div>
    </form>`);
    document.getElementById('m-close').onclick = closeModal;
    document.getElementById('nt-form').onsubmit = async (ev) => {
      ev.preventDefault();
      const r = await api('/api/tickets/create', { method: 'POST', body: JSON.stringify({ subject: ev.target.subject.value, category: ev.target.category.value, priority: ev.target.priority.value, description: ev.target.description.value }) });
      closeModal(); ui.activeTicketId = r.id; toast('Support ticket created.'); render();
    };
  });
  document.getElementById('ticket-reply-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    await api('/api/tickets/reply', { method: 'POST', body: JSON.stringify({ ticketId: Number(e.target.dataset.tid), body: e.target.body.value }) });
    render();
  });

  // Chat
  $app.querySelectorAll('[data-thread]').forEach((el) => el.addEventListener('click', () => {
    go('chat', { threadKey: el.dataset.thread, peerId: Number(el.dataset.peer), listingId: el.dataset.lid ? Number(el.dataset.lid) : null, bookingId: el.dataset.bid ? Number(el.dataset.bid) : null });
  }));
  document.getElementById('chat-send-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const r = await api('/api/messages/send', { method: 'POST', body: JSON.stringify({ receiverId: ui.chatPeerId, body: e.target.body.value, listingId: ui.chatListingId, bookingId: ui.chatBookingId }) });
    ui.activeThreadKey = r.threadKey; render();
  });

  // Admin Console events
  $app.querySelectorAll('[data-admin-sec]').forEach((el) => el.addEventListener('click', () => { ui.adminSection = el.dataset.adminSec; render(); }));
  $app.querySelectorAll('[data-al-tab]').forEach((el) => el.addEventListener('click', () => { ui.adminListingsTab = Number(el.dataset.alTab); render(); }));
  $app.querySelectorAll('[data-adm-susp]').forEach((el) => el.addEventListener('click', async () => {
    await api('/api/admin/user-suspend', { method: 'POST', body: JSON.stringify({ userId: Number(el.dataset.admSusp), suspend: el.dataset.val === 'true', reason: 'Updated in Admin Control Center' }) });
    toast('User status updated & logged.'); render();
  }));
  $app.querySelectorAll('[data-adm-role]').forEach((el) => el.addEventListener('change', async () => {
    try { await api('/api/admin/user-role', { method: 'POST', body: JSON.stringify({ userId: Number(el.dataset.admRole), role: el.value }) }); toast('Role updated.'); render(); }
    catch (err) { toast(err.message); render(); }
  }));
  $app.querySelectorAll('[data-adm-mod]').forEach((el) => el.addEventListener('click', async () => {
    await api('/api/admin/listing-moderate', { method: 'POST', body: JSON.stringify({ listingId: Number(el.dataset.admMod), status: el.dataset.st, note: 'Moderated via Admin Console' }) });
    toast(`Listing marked ${labelize(el.dataset.st)}.`); render();
  }));
  $app.querySelectorAll('[data-adm-rep]').forEach((el) => el.addEventListener('click', async () => {
    await api('/api/admin/report-resolve', { method: 'POST', body: JSON.stringify({ reportId: Number(el.dataset.admRep), status: el.dataset.st }) });
    toast('Report updated.'); render();
  }));
  $app.querySelectorAll('[data-adm-disp]').forEach((el) => el.addEventListener('click', () => {
    const did = Number(el.dataset.admDisp); const st = el.dataset.st;
    openModal(`<h3 style="margin:0 0 8px">Record decision (${labelize(st)})</h3><form id="dd-form">
      <div class="field"><label>Evidence-based rationale</label><textarea class="textarea" name="decision" required minlength="5"></textarea></div>
      <div class="row" style="justify-content:flex-end"><button type="button" class="btn btn-outline" id="m-close">Cancel</button><button type="submit" class="btn btn-accent">Save</button></div>
    </form>`);
    document.getElementById('m-close').onclick = closeModal;
    document.getElementById('dd-form').onsubmit = async (ev) => {
      ev.preventDefault();
      await api('/api/admin/dispute-resolve', { method: 'POST', body: JSON.stringify({ disputeId: did, status: st, decision: ev.target.decision.value }) });
      closeModal(); toast('Dispute decision logged.'); render();
    };
  }));
  $app.querySelectorAll('[data-adm-tst]').forEach((el) => el.addEventListener('click', async () => {
    await api('/api/admin/ticket-status', { method: 'POST', body: JSON.stringify({ ticketId: Number(el.dataset.admTst), status: el.dataset.st }) });
    toast('Ticket status updated.'); render();
  }));
  $app.querySelectorAll('.adm-ticket-reply').forEach((form) => form.addEventListener('submit', async (e) => {
    e.preventDefault();
    await api('/api/tickets/reply', { method: 'POST', body: JSON.stringify({ ticketId: Number(form.dataset.tid), body: form.body.value, isInternal: form.isInternal.checked }) });
    toast(form.isInternal.checked ? 'Internal note saved.' : 'Reply sent.'); render();
  }));
  document.getElementById('btn-export-csv')?.addEventListener('click', async () => {
    const headers = ui.token ? { Authorization: `Bearer ${ui.token}` } : {};
    const r = await fetch('/api/admin/payments.csv', { headers, credentials: 'same-origin' });
    const txt = await r.text();
    const blob = new Blob([txt], { type: 'text/csv' });
    const a = document.createElement('a'); a.href = URL.createObjectURL(blob); a.download = 'sharespace-payments.csv'; a.click();
    toast('Payments CSV exported.');
  });
  document.getElementById('btn-new-faq')?.addEventListener('click', () => {
    openModal(`<h3 style="margin:0 0 8px">Add FAQ article</h3><form id="nf-form">
      <div class="field"><label>Topic</label><select class="select" name="category">${HELP_TOPICS.slice(1).map((t) => `<option>${esc(t)}</option>`).join('')}</select></div>
      <div class="field"><label>Question</label><input class="input" name="question" required/></div>
      <div class="field"><label>Answer</label><textarea class="textarea" name="answer" required></textarea></div>
      <div class="row" style="justify-content:flex-end"><button type="button" class="btn btn-outline" id="m-close">Cancel</button><button type="submit" class="btn btn-accent">Save</button></div>
    </form>`);
    document.getElementById('m-close').onclick = closeModal;
    document.getElementById('nf-form').onsubmit = async (ev) => {
      ev.preventDefault();
      await api('/api/admin/faq-save', { method: 'POST', body: JSON.stringify({ category: ev.target.category.value, question: ev.target.question.value, answer: ev.target.answer.value }) });
      closeModal(); toast('FAQ published.'); render();
    };
  });
  $app.querySelectorAll('[data-del-faq]').forEach((el) => el.addEventListener('click', async () => {
    await api('/api/admin/faq-delete', { method: 'POST', body: JSON.stringify({ id: Number(el.dataset.delFaq) }) });
    toast('FAQ deleted.'); render();
  }));
  $app.querySelectorAll('.adm-setting-form').forEach((form) => form.addEventListener('submit', async (e) => {
    e.preventDefault();
    await api('/api/admin/setting-save', { method: 'POST', body: JSON.stringify({ key: form.dataset.key, value: form.value.value }) });
    toast('Setting saved & logged.'); render();
  }));
}

loadState().catch((err) => {
  $app.innerHTML = `<div style="padding:48px;text-align:center">Failed to connect to SHARESPACE server: ${esc(err.message)}</div>`;
});
