import { useMemo, useState } from 'react';
import {
  Check,
  Copy,
  Database,
  FileCode2,
  MapPin,
  ShieldCheck,
  Terminal,
  Calculator,
} from 'lucide-react';

type TabKey = 'architecture' | 'schema' | 'api' | 'algorithms' | 'run';

const SCHEMA_TABLES: Array<{ name: string; purpose: string; keyColumns: string }> = [
  { name: 'users', purpose: 'Accounts across FARMER, OWNER, ADMIN roles (no admin self-signup)', keyColumns: 'email UNIQUE, phone UNIQUE, role, password_hash, preferred_language, active' },
  { name: 'farmer_profiles', purpose: 'Farm location, land size (acres), and coordinates', keyColumns: 'user_id UNIQUE FK, district_id, mandal_id, village_id, land_size_acres' },
  { name: 'owner_profiles', purpose: 'Machinery owner business details and admin verification', keyColumns: 'user_id UNIQUE FK, verification_status, verified_by, verified_at' },
  { name: 'districts', purpose: 'All 26 Andhra Pradesh districts with published HQ coordinates', keyColumns: 'name UNIQUE, code UNIQUE, state_name, latitude, longitude' },
  { name: 'mandals', purpose: 'Mandal hierarchy linked to districts', keyColumns: 'district_id FK, (district_id, name) UNIQUE, latitude, longitude' },
  { name: 'villages', purpose: 'Village hierarchy with CSV dataset import support', keyColumns: 'mandal_id FK, (mandal_id, name) UNIQUE, pincode, latitude, longitude' },
  { name: 'machinery_categories', purpose: 'Admin-editable catalog (12 AP categories seeded)', keyColumns: 'name UNIQUE, slug UNIQUE, default_hours_per_acre, active' },
  { name: 'agricultural_activities', purpose: '9 farming tasks mapped to machinery categories', keyColumns: 'name UNIQUE, slug UNIQUE, active' },
  { name: 'category_activity_mappings', purpose: 'Configurable suitability weights (0.000–1.000)', keyColumns: '(category_id, activity_id) UNIQUE, suitability_score, is_primary' },
  { name: 'machinery', purpose: 'Listings strictly without horsepower or mechanical specs', keyColumns: 'owner_id FK, category_id FK, price, pricing_type, transport_charge_per_km, operator_included, fuel_included, approval_status, version' },
  { name: 'availability_slots', purpose: 'Booked windows and owner maintenance blocks', keyColumns: 'machinery_id FK, start_time, end_time, slot_type, booking_id FK' },
  { name: 'bookings', purpose: 'Individual bookings with immutable BigDecimal price snapshots', keyColumns: 'reference_number UNIQUE, idempotency_key UNIQUE, base_cost, transport_cost, total_cost, status, version' },
  { name: 'payments', purpose: 'Cash on Service and clearly-labeled Simulated UPI only', keyColumns: 'booking_id UNIQUE FK, transaction_reference UNIQUE, method, status, simulated' },
  { name: 'reviews', purpose: 'One verified review per completed booking by renting farmer', keyColumns: 'booking_id UNIQUE FK, machinery_id FK, farmer_id FK, rating (1–5)' },
  { name: 'notifications', purpose: 'Persistent in-app alerts with read tracking', keyColumns: 'user_id FK, event_type, is_read, read_at' },
  { name: 'complaints', purpose: 'Support dispute queue resolved by administrators', keyColumns: 'reporter_id FK, booking_id FK, status, resolution_notes' },
  { name: 'audit_logs', purpose: 'Immutable admin/security/booking action trail', keyColumns: 'actor_user_id FK, action, entity_type, entity_id' },
];

const API_GROUPS: Array<{ group: string; routes: Array<{ method: string; path: string; note: string }> }> = [
  {
    group: 'Authentication & Profile',
    routes: [
      { method: 'POST', path: '/api/auth/register', note: 'FARMER or OWNER only; ADMIN blocked with 403' },
      { method: 'POST', path: '/api/auth/login', note: 'Rate-limited BCrypt verification returning JWT' },
      { method: 'GET', path: '/api/auth/me', note: 'Authenticated user summary and AP profile' },
      { method: 'PUT', path: '/api/auth/profile', note: 'Update profile, language (en/te), and location' },
    ],
  },
  {
    group: 'Locations, Categories & Machinery',
    routes: [
      { method: 'GET', path: '/api/locations/districts', note: '26 Andhra Pradesh districts' },
      { method: 'GET', path: '/api/locations/districts/{id}/mandals', note: 'Dependent mandal list' },
      { method: 'GET', path: '/api/locations/mandals/{id}/villages', note: 'Dependent village list' },
      { method: 'GET', path: '/api/machinery', note: 'Public approved listings search' },
      { method: 'GET', path: '/api/machinery/nearby', note: 'Haversine radius filter (5–100 km)' },
      { method: 'POST', path: '/api/machinery', note: 'Create listing (OWNER/ADMIN, enters PENDING)' },
      { method: 'POST', path: '/api/machinery/upload-image', note: 'Magic-byte checked JPG/PNG/WebP upload' },
    ],
  },
  {
    group: 'Optimization, Routing & Bookings',
    routes: [
      { method: 'POST', path: '/api/recommendations', note: '0.45 Cost + 0.25 Distance + 0.15 Rating + 0.15 Suitability' },
      { method: 'POST', path: '/api/pricing/estimate', note: 'Exact BigDecimal base + transport breakdown' },
      { method: 'POST', path: '/api/routes/estimate', note: 'OSRM / OpenRouteService with Haversine fallback' },
      { method: 'POST', path: '/api/bookings', note: 'PESSIMISTIC_WRITE lock + idempotency key' },
      { method: 'PATCH', path: '/api/bookings/{id}/status', note: 'Validated lifecycle transitions' },
      { method: 'POST', path: '/api/bookings/{id}/cancel', note: 'Cancellation with slot release' },
      { method: 'POST', path: '/api/payments/simulate', note: 'Cash on Service / Simulated UPI only' },
    ],
  },
  {
    group: 'Dashboards & Admin',
    routes: [
      { method: 'GET', path: '/api/farmer/dashboard', note: 'Farmer bookings, spending, estimated savings' },
      { method: 'GET', path: '/api/owner/dashboard', note: 'Owner earnings, requests, utilization %' },
      { method: 'GET', path: '/api/admin/dashboard', note: 'District & category demand, monthly trends' },
      { method: 'PATCH', path: '/api/admin/owners/{userId}/verify', note: 'Verify or reject machinery owner' },
      { method: 'PATCH', path: '/api/admin/machinery/{id}/approval', note: 'Approve or reject listing' },
      { method: 'POST', path: '/api/admin/locations/import', note: 'Official AP CSV dataset importer' },
    ],
  },
];

const CATEGORIES = [
  { name: 'Tractor', use: 'Multi-purpose hauling and field implements', image: '/src/assets/images/agrisync_hero_field_1797703327844.jpg' },
  { name: 'Rotavator', use: 'Primary and secondary seedbed preparation', image: '/src/assets/images/agrisync_rotavator_1797703329410.jpg' },
  { name: 'Harvester', use: 'Paddy, maize, and grain crop harvesting', image: '/src/assets/images/agrisync_harvester_1797703329195.jpg' },
  { name: 'Rice Transplanter', use: 'Wet-field paddy seedling transplanting', image: '/src/assets/images/agrisync_transplanter_1797703329780.jpg' },
];

const OTHER_CATEGORIES = [
  'Cultivator', 'Plough', 'Seed Drill', 'Power Tiller',
  'Agricultural Sprayer', 'Thresher', 'Tractor Trailer', 'Land Leveler',
];

function CopyCommand({ command }: { command: string }) {
  const [copied, setCopied] = useState(false);
  const copy = () => {
    navigator.clipboard?.writeText(command).catch(() => {});
    setCopied(true);
    window.setTimeout(() => setCopied(false), 1800);
  };
  return (
    <div className="flex items-center justify-between gap-3 bg-[#162019] text-[#E9F0EA] rounded-lg px-4 py-3 text-xs font-mono">
      <code className="overflow-x-auto whitespace-nowrap">{command}</code>
      <button
        type="button"
        onClick={copy}
        className="inline-flex items-center gap-1.5 text-[#A7D3B4] hover:text-white shrink-0"
        aria-label="Copy command"
      >
        {copied ? <Check className="w-3.5 h-3.5" /> : <Copy className="w-3.5 h-3.5" />}
        <span>{copied ? 'Copied' : 'Copy'}</span>
      </button>
    </div>
  );
}

export default function App() {
  const [activeTab, setActiveTab] = useState<TabKey>('architecture');
  const [pricingType, setPricingType] = useState<'PER_HOUR' | 'PER_DAY' | 'PER_ACRE'>('PER_HOUR');
  const [unitPrice, setUnitPrice] = useState('650');
  const [units, setUnits] = useState('4');
  const [roadKm, setRoadKm] = useState('8.5');
  const [perKmCharge, setPerKmCharge] = useState('18');
  const [billingMode, setBillingMode] = useState<'ROUND_TRIP' | 'ONE_WAY'>('ROUND_TRIP');
  const [ratingVal, setRatingVal] = useState('4.4');
  const [suitabilityVal, setSuitabilityVal] = useState('1.0');

  const formulaResult = useMemo(() => {
    const p = Math.max(0, Number(unitPrice) || 0);
    const u = Math.max(0, Number(units) || 0);
    const km = Math.max(0, Number(roadKm) || 0);
    const r = Math.max(0, Number(perKmCharge) || 0);
    const base = p * u;
    const billableKm = billingMode === 'ROUND_TRIP' ? km * 2 : km;
    const transport = billableKm * r;
    const total = base + transport;
    const ratingScore = Math.max(0, Math.min(1, (Number(ratingVal) || 0) / 5));
    const suitScore = Math.max(0, Math.min(1, Number(suitabilityVal) || 0));
    const partialWeighted = 0.15 * ratingScore + 0.15 * suitScore;
    return { base, billableKm, transport, total, ratingScore, suitScore, partialWeighted };
  }, [unitPrice, units, roadKm, perKmCharge, billingMode, ratingVal, suitabilityVal]);

  const jumpTo = (tab: TabKey) => {
    setActiveTab(tab);
    document.getElementById('explorer')?.scrollIntoView({ behavior: 'smooth' });
  };

  return (
    <div className="min-h-screen bg-[#FBFBF7] text-[#1C241E]">
      {/* Strict 3-zone Top Bar */}
      <header className="bg-white border-b border-[#DCE3DC] sticky top-0 z-30">
        <div className="max-w-7xl mx-auto px-6 h-16 flex items-center justify-between gap-8">
          <a href="#top" className="text-xl font-bold tracking-tight text-[#14532D] whitespace-nowrap shrink-0">
            AgriSync
          </a>
          <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-[#3F4D42]">
            <button type="button" onClick={() => jumpTo('architecture')} className="hover:text-[#14532D] whitespace-nowrap shrink-0">Architecture</button>
            <button type="button" onClick={() => jumpTo('schema')} className="hover:text-[#14532D] whitespace-nowrap shrink-0">Schema</button>
            <button type="button" onClick={() => jumpTo('api')} className="hover:text-[#14532D] whitespace-nowrap shrink-0">API Docs</button>
            <button type="button" onClick={() => jumpTo('algorithms')} className="hover:text-[#14532D] whitespace-nowrap shrink-0">Algorithms</button>
          </nav>
          <button
            type="button"
            onClick={() => jumpTo('run')}
            className="px-4 py-2 text-sm font-medium text-white bg-[#14532D] rounded-lg hover:bg-[#166534] transition-colors whitespace-nowrap shrink-0"
          >
            Run Locally
          </button>
        </div>
      </header>

      {/* Hero Split */}
      <section id="top" className="bg-white border-b border-[#DCE3DC]">
        <div className="max-w-7xl mx-auto px-6 py-14 lg:py-20 grid grid-cols-1 lg:grid-cols-12 gap-10 items-stretch">
          <div className="lg:col-span-6 flex flex-col justify-center space-y-6">
            <h1 className="text-4xl lg:text-5xl font-bold tracking-tight text-[#14532D] leading-[1.12]">
              Modern Farming. Affordable Machinery.
            </h1>
            <p className="text-lg text-[#4B584E] max-w-xl leading-relaxed">
              Access the agricultural machinery you need, when you need it, without the burden of ownership.
            </p>
            <p className="text-sm text-[#556358] max-w-xl leading-relaxed">
              Java 21, Spring Boot, MySQL, and React (JSX) are generated in full under <span className="font-mono text-[#14532D]">AgriSync/</span> for local VS Code use. Because Java, Maven, and MySQL are unavailable in this browser sandbox, no substitute Node backend or mock API is wired here.
            </p>
            <div className="flex flex-wrap gap-3 pt-1">
              <button
                type="button"
                onClick={() => jumpTo('run')}
                className="px-6 py-3 bg-[#14532D] text-white rounded-lg text-sm font-semibold hover:bg-[#166534] whitespace-nowrap"
              >
                Local Setup Guide
              </button>
              <button
                type="button"
                onClick={() => jumpTo('schema')}
                className="px-6 py-3 border border-[#14532D] text-[#14532D] rounded-lg text-sm font-semibold hover:bg-[#EFF5F0] whitespace-nowrap"
              >
                Inspect 17-Table Schema
              </button>
            </div>
          </div>

          <div className="lg:col-span-6">
            <div className="h-full min-h-[300px] rounded-xl overflow-hidden border border-[#DCE3DC] bg-[#EFF3EE]">
              <img
                src="/src/assets/images/agrisync_hero_field_1797703327844.jpg"
                alt="Tractor operating in lush green terraced paddy fields in Andhra Pradesh at golden hour"
                className="w-full h-full object-cover"
                referrerPolicy="no-referrer"
              />
            </div>
          </div>
        </div>
      </section>

      {/* Factual project inventory strip */}
      <section className="max-w-7xl mx-auto px-6 py-8">
        <div className="grid grid-cols-2 md:grid-cols-4 gap-4 tabular-nums">
          {[
            ['MySQL Tables', '17', 'Flyway V1 + V2 migrations'],
            ['AP Districts', '26', 'Published HQ coordinates'],
            ['Categories', '12', 'No mechanical specs'],
            ['User Roles', '3', 'Farmer, Owner, Admin'],
          ].map(([label, value, detail]) => (
            <div key={label} className="bg-white border border-[#DCE3DC] rounded-xl p-5">
              <div className="text-xs text-[#556358]">{label}</div>
              <div className="text-2xl font-bold text-[#14532D] mt-1">{value}</div>
              <div className="text-xs text-[#6B786E] mt-0.5">{detail}</div>
            </div>
          ))}
        </div>
      </section>

      {/* Category visual showcase (4 real generated photos + remaining 8 typographic) */}
      <section className="max-w-7xl mx-auto px-6 py-8 space-y-6">
        <div className="flex flex-wrap items-baseline justify-between gap-2">
          <h2 className="text-2xl font-semibold text-[#1C241E]">Supported Machinery Categories</h2>
          <span className="text-xs text-[#556358]">Owner forms exclude horsepower and other mechanical specs</span>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
          {CATEGORIES.map((cat) => (
            <article key={cat.name} className="bg-white border border-[#DCE3DC] rounded-xl overflow-hidden flex flex-col">
              <div className="aspect-[4/3] bg-[#EFF3EE] overflow-hidden">
                <img src={cat.image} alt={cat.name} className="w-full h-full object-cover" referrerPolicy="no-referrer" />
              </div>
              <div className="p-4">
                <h3 className="font-semibold text-[#14532D] text-sm">{cat.name}</h3>
                <p className="text-xs text-[#556358] mt-1">{cat.use}</p>
              </div>
            </article>
          ))}
        </div>
        <div className="flex flex-wrap items-center gap-x-4 gap-y-2 text-sm text-[#4B584E] pt-1">
          <span className="font-medium text-[#1C241E]">Also in catalog:</span>
          {OTHER_CATEGORIES.map((name, idx) => (
            <span key={name}>
              {name}
              {idx < OTHER_CATEGORIES.length - 1 ? <span className="ml-4 text-[#C2CEC3]" aria-hidden="true">·</span> : null}
            </span>
          ))}
        </div>
      </section>

      {/* Interactive Blueprint Explorer */}
      <section id="explorer" className="max-w-7xl mx-auto px-6 py-12 space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <h2 className="text-2xl font-semibold text-[#1C241E]">Exported Project Explorer</h2>
          <div className="inline-flex flex-wrap gap-1 p-1 bg-[#EAEFEA] rounded-lg">
            {([
              ['architecture', 'Structure'],
              ['schema', 'MySQL Schema'],
              ['api', 'REST APIs'],
              ['algorithms', 'Cost Formula'],
              ['run', 'VS Code Run'],
            ] as Array<[TabKey, string]>).map(([key, label]) => (
              <button
                key={key}
                type="button"
                onClick={() => setActiveTab(key)}
                className={`px-3.5 py-2 text-xs font-medium rounded-md transition-colors whitespace-nowrap ${
                  activeTab === key ? 'bg-white text-[#14532D] shadow-sm' : 'text-[#4B584E] hover:text-[#14532D]'
                }`}
              >
                {label}
              </button>
            ))}
          </div>
        </div>

        {activeTab === 'architecture' && (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
            <div className="lg:col-span-7 bg-white border border-[#DCE3DC] rounded-xl p-6 space-y-3">
              <div className="flex items-center gap-2 text-[#14532D] font-semibold text-sm">
                <FileCode2 className="w-4 h-4" /> Generated Directory Layout
              </div>
              <pre className="text-xs font-mono text-[#2F3B32] bg-[#F5F7F5] rounded-lg p-4 overflow-x-auto leading-relaxed">
{`AgriSync/
├── agrisync-backend/              # Java 21 + Spring Boot 3.4.2 + Maven
│   ├── pom.xml, mvnw, mvnw.cmd, .env.example
│   └── src/
│       ├── main/java/com/agrisync/
│       │   ├── config/            # SecurityConfig, OpenApiConfig, CacheConfig, DevDataInitializer
│       │   ├── controller/        # Auth, Location, Reference, Machinery, Optimization, Booking, Engagement, Dashboard, Admin
│       │   ├── dto/               # Validated request/response Java records
│       │   ├── entity/            # 17 JPA entities + strict enums
│       │   ├── exception/         # GlobalExceptionHandler (@RestControllerAdvice)
│       │   ├── integration/       # RoutingService (OSRM / OpenRouteService + Haversine fallback)
│       │   ├── optimization/      # CostCalculationService (BigDecimal) + RecommendationService
│       │   ├── repository/        # Spring Data JPA + PESSIMISTIC_WRITE booking lock
│       │   ├── security/          # JwtService, JwtAuthenticationFilter, AuthRateLimitFilter
│       │   ├── service/           # Auth, Location (+CSV import), Machinery, Booking, Payment, Review, Notification, Complaint, Dashboard
│       │   └── util/              # HaversineUtil, FileUploadService (magic-byte + path confinement)
│       ├── main/resources/
│       │   ├── application.properties, application-dev.properties
│       │   └── db/migration/      # V1__init_schema.sql, V2__seed_ap_reference_data.sql
│       └── test/java/com/agrisync/ # JUnit 5, Mockito & Testcontainers MySQL integration test
├── agrisync-frontend/             # Pure React (JSX) + Vite + Tailwind + Leaflet + Recharts + i18next
│   ├── package.json, vite.config.js, index.html, .env.example
│   └── src/{components,context,hooks,layouts,locales,pages,routes,services,utils}
├── database/setup.sql
├── docs/{API.md,ER_DIAGRAM.md,ALGORITHMS.md}
└── README.md`}
              </pre>
            </div>
            <div className="lg:col-span-5 space-y-4">
              <div className="bg-white border border-[#DCE3DC] rounded-xl p-6 space-y-2">
                <div className="flex items-center gap-2 font-semibold text-sm text-[#14532D]">
                  <ShieldCheck className="w-4 h-4" /> Security & Concurrency Safeguards
                </div>
                <ul className="text-sm text-[#4B584E] space-y-2 leading-relaxed">
                  <li>BCrypt password hashing, stateless JWT auth, auth rate limiting, and restricted CORS.</li>
                  <li>Admin accounts cannot be self-registered.</li>
                  <li>Booking creation locks the machinery row with <span className="font-mono text-xs">PESSIMISTIC_WRITE</span> and supports idempotency keys.</li>
                  <li>Uploaded images verify MIME type, size limit (5 MB), file magic bytes, and normalized directory confinement.</li>
                </ul>
              </div>
              <div className="bg-white border border-[#DCE3DC] rounded-xl p-6 space-y-2">
                <div className="flex items-center gap-2 font-semibold text-sm text-[#854D0E]">
                  <MapPin className="w-4 h-4" /> Honest AP Data & Routing Policy
                </div>
                <p className="text-sm text-[#4B584E] leading-relaxed">
                  Seeds all 26 Andhra Pradesh districts with published HQ coordinates plus 30 mandals and 35 towns/villages. Additional revenue villages import via CSV without fabricating coordinates. Routing falls back to straight-line Haversine distance only with an explicit approximation notice.
                </p>
              </div>
            </div>
          </div>
        )}

        {activeTab === 'schema' && (
          <div className="bg-white border border-[#DCE3DC] rounded-xl overflow-x-auto">
            <div className="px-5 py-4 border-b border-[#EDF1EC] flex items-center gap-2 text-sm font-semibold text-[#14532D]">
              <Database className="w-4 h-4" /> MySQL Schema (agrisync_db · ddl-auto=validate)
            </div>
            <table className="w-full text-sm">
              <thead className="bg-[#F5F7F5] text-xs text-[#4B584E]">
                <tr>
                  <th className="text-left px-4 py-3">Table</th>
                  <th className="text-left px-4 py-3">Responsibility</th>
                  <th className="text-left px-4 py-3">Key Columns & Constraints</th>
                </tr>
              </thead>
              <tbody>
                {SCHEMA_TABLES.map((t) => (
                  <tr key={t.name} className="border-t border-[#EDF1EC]">
                    <td className="px-4 py-3 font-mono text-xs font-medium text-[#14532D] whitespace-nowrap">{t.name}</td>
                    <td className="px-4 py-3 text-[#2F3B32]">{t.purpose}</td>
                    <td className="px-4 py-3 font-mono text-xs text-[#556358]">{t.keyColumns}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {activeTab === 'api' && (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
            {API_GROUPS.map((g) => (
              <div key={g.group} className="bg-white border border-[#DCE3DC] rounded-xl overflow-hidden">
                <div className="px-5 py-3.5 bg-[#F5F7F5] border-b border-[#DCE3DC] font-semibold text-sm text-[#14532D]">{g.group}</div>
                <div className="divide-y divide-[#EDF1EC]">
                  {g.routes.map((r) => (
                    <div key={`${r.method}-${r.path}`} className="px-5 py-3 text-xs space-y-0.5">
                      <div className="font-mono">
                        <span className="font-semibold text-[#854D0E] mr-2">{r.method}</span>
                        <span className="text-[#1C241E]">{r.path}</span>
                      </div>
                      <div className="text-[#556358]">{r.note}</div>
                    </div>
                  ))}
                </div>
              </div>
            ))}
          </div>
        )}

        {activeTab === 'algorithms' && (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
            <div className="lg:col-span-7 bg-white border border-[#DCE3DC] rounded-xl p-6 space-y-4">
              <div className="flex items-center gap-2 font-semibold text-sm text-[#14532D]">
                <Calculator className="w-4 h-4" /> Cost Formula Verifier (matches CostCalculationService.java)
              </div>
              <p className="text-xs text-[#556358]">
                Pure formula check matching the backend BigDecimal math. No database or mock API calls are made.
              </p>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-sm">
                <div>
                  <label className="block text-xs text-[#4B584E] mb-1">Pricing Type</label>
                  <select value={pricingType} onChange={(e) => setPricingType(e.target.value as 'PER_HOUR' | 'PER_DAY' | 'PER_ACRE')} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 bg-white">
                    <option value="PER_HOUR">Per Hour</option>
                    <option value="PER_DAY">Per Day</option>
                    <option value="PER_ACRE">Per Acre</option>
                  </select>
                </div>
                <div>
                  <label className="block text-xs text-[#4B584E] mb-1">Unit Price (₹)</label>
                  <input type="number" min="0" value={unitPrice} onChange={(e) => setUnitPrice(e.target.value)} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 tabular-nums" />
                </div>
                <div>
                  <label className="block text-xs text-[#4B584E] mb-1">
                    {pricingType === 'PER_HOUR' ? 'Hours' : pricingType === 'PER_DAY' ? 'Days' : 'Acres'}
                  </label>
                  <input type="number" min="0" step="0.5" value={units} onChange={(e) => setUnits(e.target.value)} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 tabular-nums" />
                </div>
                <div>
                  <label className="block text-xs text-[#4B584E] mb-1">One-Way Road km</label>
                  <input type="number" min="0" step="0.1" value={roadKm} onChange={(e) => setRoadKm(e.target.value)} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 tabular-nums" />
                </div>
                <div>
                  <label className="block text-xs text-[#4B584E] mb-1">Transport (₹/km)</label>
                  <input type="number" min="0" value={perKmCharge} onChange={(e) => setPerKmCharge(e.target.value)} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 tabular-nums" />
                </div>
                <div>
                  <label className="block text-xs text-[#4B584E] mb-1">Billing Mode</label>
                  <select value={billingMode} onChange={(e) => setBillingMode(e.target.value as 'ROUND_TRIP' | 'ONE_WAY')} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 bg-white">
                    <option value="ROUND_TRIP">Round Trip (×2)</option>
                    <option value="ONE_WAY">One Way (×1)</option>
                  </select>
                </div>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm pt-2 border-t border-[#EDF1EC]">
                <div>
                  <label className="block text-xs text-[#4B584E] mb-1">Rating (0–5, neutral 2.5 if unrated)</label>
                  <input type="number" min="0" max="5" step="0.1" value={ratingVal} onChange={(e) => setRatingVal(e.target.value)} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 tabular-nums" />
                </div>
                <div>
                  <label className="block text-xs text-[#4B584E] mb-1">Activity Suitability (0–1)</label>
                  <input type="number" min="0" max="1" step="0.05" value={suitabilityVal} onChange={(e) => setSuitabilityVal(e.target.value)} className="w-full border border-[#CBD5CC] rounded-lg px-3 py-2 tabular-nums" />
                </div>
              </div>
            </div>

            <div className="lg:col-span-5 bg-white border border-[#DCE3DC] rounded-xl p-6 space-y-3 text-sm tabular-nums">
              <h3 className="font-semibold text-[#14532D]">Calculated Breakdown</h3>
              <div className="flex justify-between"><span>Base rental cost</span><span>₹{formulaResult.base.toFixed(2)}</span></div>
              <div className="flex justify-between"><span>Billable distance ({billingMode})</span><span>{formulaResult.billableKm.toFixed(3)} km</span></div>
              <div className="flex justify-between"><span>Transport cost</span><span>₹{formulaResult.transport.toFixed(2)}</span></div>
              <div className="flex justify-between pt-3 border-t border-[#EDF1EC] text-lg font-bold text-[#14532D]">
                <span>Total Estimate</span>
                <span>₹{formulaResult.total.toFixed(2)}</span>
              </div>
              <div className="pt-3 border-t border-[#EDF1EC] text-xs text-[#4B584E] space-y-1">
                <div><strong>Scoring formula:</strong> 0.45×Cost + 0.25×Distance + 0.15×Rating + 0.15×Suitability</div>
                <div>Rating contribution (15%): {(0.15 * formulaResult.ratingScore).toFixed(4)}</div>
                <div>Suitability contribution (15%): {(0.15 * formulaResult.suitScore).toFixed(4)}</div>
                <div>Combined quality portion (max 0.30): {formulaResult.partialWeighted.toFixed(4)}</div>
              </div>
            </div>
          </div>
        )}

        {activeTab === 'run' && (
          <div className="bg-white border border-[#DCE3DC] rounded-xl p-6 space-y-5">
            <div className="flex items-center gap-2 text-sm font-semibold text-[#14532D]">
              <Terminal className="w-4 h-4" /> Exact Local VS Code Run Instructions
            </div>
            <div className="space-y-2">
              <div className="text-xs font-medium text-[#3F4D42]">1. Initialize MySQL 8.0+ database (port 3306)</div>
              <CopyCommand command="mysql -u root -p < database/setup.sql" />
            </div>
            <div className="space-y-2">
              <div className="text-xs font-medium text-[#3F4D42]">2. Run Spring Boot tests and dev profile backend (port 8080)</div>
              <CopyCommand command="cd agrisync-backend && mvn clean test && mvn spring-boot:run -Dspring-boot.run.profiles=dev" />
            </div>
            <div className="space-y-2">
              <div className="text-xs font-medium text-[#3F4D42]">3. Install & run React (JSX) frontend (port 5173)</div>
              <CopyCommand command="cd agrisync-frontend && cp .env.example .env && npm install && npm run dev" />
            </div>
            <div className="space-y-2">
              <div className="text-xs font-medium text-[#3F4D42]">4. Optional Testcontainers MySQL integration test (requires Docker)</div>
              <CopyCommand command="cd agrisync-backend && RUN_MYSQL_IT=true mvn test" />
            </div>
            <div className="pt-3 border-t border-[#EDF1EC] text-xs text-[#4B584E] space-y-1">
              <p><strong>Dev profile accounts</strong> (seeded only when users table is empty via <span className="font-mono">DevDataInitializer</span>):</p>
              <p>Admin: <span className="font-mono">admin@agrisync.in</span> (password from <span className="font-mono">AGRISYNC_ADMIN_PASSWORD</span>, dev default in <span className="font-mono">application-dev.properties</span>)</p>
              <p>Farmers (15): <span className="font-mono">farmer1@dev.agrisync.in</span> … <span className="font-mono">farmer15@dev.agrisync.in</span> (password from <span className="font-mono">AGRISYNC_DEV_SEED_PASSWORD</span>)</p>
              <p>Owners (15): <span className="font-mono">owner1@dev.agrisync.in</span> … <span className="font-mono">owner15@dev.agrisync.in</span> (password from <span className="font-mono">AGRISYNC_DEV_SEED_PASSWORD</span>)</p>
            </div>
          </div>
        )}
      </section>

      <footer className="bg-white border-t border-[#DCE3DC] py-8 mt-8">
        <div className="max-w-7xl mx-auto px-6 flex flex-wrap items-center justify-between gap-4 text-xs text-[#556358]">
          <span>AgriSync · Andhra Pradesh Agricultural Machinery Rental Platform</span>
          <span>Java 21 · Spring Boot 3.4 · MySQL 8 · Flyway · React (JSX)</span>
        </div>
      </footer>
    </div>
  );
}
