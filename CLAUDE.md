# CLAUDE.md — WorldMonitor Mobile

Everything a Claude agent needs to understand this project, contribute without repeating solved discussions, and share the product vision.

---

## What This Is

**WorldMonitor Mobile** — a native Android app (KMP-ready for iOS Phase 3) for [worldmonitor.app](https://worldmonitor.app), a real-time global intelligence dashboard aggregating 30+ data sources: news, markets, conflict events, aviation, maritime, cyber, climate, and AI analysis.

**Why mobile?** The web app is desktop-first (1200px+, dense monospace, mouse-driven). Mobile users have no native experience. The mobile app can be *better* in key ways the web can't match:
- Push alerts that wake you up during military escalations
- Home screen widgets for glance-level situational awareness
- Offline-first — cached intelligence in airplane mode (key for travellers)
- Biometric lock on sensitive panels (Phase 2)
- Live Activity / Dynamic Island (Phase 3 iOS)

**12-month goal:** Android MVP → Play Store → iOS port → 50k+ DAU

---

## Architecture

```
composeApp (Compose UI + Navigation Compose KMP)
    │  collectAsStateWithLifecycle()
    │  dispatch UiIntent
    ▼
shared/presentation (KMP ViewModel, lifecycle-viewmodel-KMP 2.8+)
    │  emits UiState via StateFlow
    ▼
shared/domain (UseCases + sealed WorldMonitorError)
    │  orchestrates repositories
    ▼
shared/data
    ├── NetworkBoundResource<T>  ← DRY stale-while-revalidate base (ONE impl, 4 repos extend it)
    ├── Ktor HTTP    →  https://worldmonitor.app/api/*   (REST/JSON, no new BE work needed)
    ├── Ktor WS      →  wss://relay.worldmonitor.app     (PRIMARY real-time stream)
    │                    ├─ .sample(300ms) on market + position flows (back-pressure)
    │                    └─ NO sampling on alert flows (every alert must deliver)
    └── SQLDelight   →  local SQLite (offline cache, stale-while-revalidate)
```

### Pattern: Clean Architecture + MVI + StateFlow

Every ViewModel follows this exact shape:
```kotlin
sealed class NewsUiState {
    data object Loading : NewsUiState()
    data class Success(val items: List<NewsItem>, val lastUpdated: Long) : NewsUiState()
    data class Error(val error: WorldMonitorError) : NewsUiState()  // typed, never String?
}
sealed class NewsIntent {
    data class Load(val category: NewsCategory) : NewsIntent()
    data class Refresh(val category: NewsCategory) : NewsIntent()
    data class SelectItem(val item: NewsItem) : NewsIntent()
}
```

### Error Hierarchy (all errors flow through this, never bare Throwable or String?)
```kotlin
sealed class WorldMonitorError {
    data class NetworkError(val cause: Throwable) : WorldMonitorError()
    data class ParseError(val cause: Throwable) : WorldMonitorError()
    data class CacheError(val cause: Throwable) : WorldMonitorError()
    data class WebSocketError(val cause: Throwable) : WorldMonitorError()
    data object OfflineError : WorldMonitorError()
}
```

---

## Module Structure

```
WorldMonitorMobile/
├── shared/                          ← ALL business logic (commonMain)
│   └── src/commonMain/kotlin/app/worldmonitor/shared/
│       ├── data/
│       │   ├── model/               # DTOs: NewsDto, MarketDto, ConflictEventDto, WsMessage
│       │   ├── remote/
│       │   │   ├── WorldMonitorApiClient.kt        # Ktor → REST /api/*
│       │   │   └── WorldMonitorWebSocketClient.kt  # Ktor WS → relay (primary real-time)
│       │   ├── local/
│       │   │   ├── WorldMonitorDatabase.sq         # SQLDelight schema (4 tables)
│       │   │   └── DatabaseDriverFactory.kt        # expect/actual (Android: AndroidSqliteDriver)
│       │   └── repository/
│       │       ├── base/NetworkBoundResource.kt    # DRY base — all 4 repos extend this
│       │       ├── NewsRepository.kt
│       │       ├── MarketsRepository.kt
│       │       ├── ConflictRepository.kt
│       │       └── AlertsRepository.kt
│       ├── domain/
│       │   ├── model/               # NewsItem, MarketTicker, ConflictEvent, AlertRule, WorldMonitorError
│       │   └── usecase/             # GetTopStoriesUseCase, GetMarketsUseCase, SubscribeLiveDataUseCase, …
│       ├── presentation/            # 5 KMP ViewModels, one per tab
│       │   ├── news/NewsViewModel.kt
│       │   ├── markets/MarketsViewModel.kt
│       │   ├── map/MapViewModel.kt              # enforces .take(2000) sorted by severity
│       │   ├── conflicts/ConflictViewModel.kt
│       │   └── alerts/AlertsViewModel.kt
│       └── di/SharedModules.kt                  # Koin module declarations (commonMain)
│
├── composeApp/                      ← Android shell only
│   └── src/androidMain/kotlin/app/worldmonitor/android/
│       ├── WorldMonitorApp.kt       # Application class → startKoin { modules(sharedModules()) }
│       ├── MainActivity.kt
│       ├── navigation/              # Navigation Compose KMP NavHost + 5-tab scaffold
│       │   ├── AppNavigation.kt
│       │   └── Routes.kt            # @Serializable route data classes (type-safe deep links)
│       ├── ui/                      # 5 Compose screens (one per tab) + shared components
│       └── push/
│           └── WorldMonitorFirebaseService.kt   # FCM → 5 notification channels
│
└── iosApp/                          ← Phase 3 only, scaffolded but inactive
```

---

## Dependency Injection (Koin 4.x) — Critical Split

**This split is non-negotiable. Getting it wrong causes `KoinApplication not started` crashes.**

```
commonMain  →  shared/di/SharedModules.kt       declares modules (networkModule, dbModule, repoModule, …)
androidMain →  WorldMonitorApp : Application    calls startKoin { modules(sharedModules()) }
Compose     →  val vm = koinViewModel<NewsViewModel>()   ← NEVER use get() or inject()
```

---

## Key Libraries & Versions (see gradle/libs.versions.toml)

| Concern | Library | Version |
|---|---|---|
| HTTP | `io.ktor:ktor-client-core` | 3.4.1 |
| WebSocket | `io.ktor:ktor-client-websockets` | 3.4.1 |
| Local DB | `app.cash.sqldelight` | 2.3.2 |
| DI | `io.insert-koin:koin-core` | 4.2.0 |
| ViewModel | `androidx.lifecycle:lifecycle-viewmodel` | 2.10.0 |
| Navigation | `org.jetbrains.androidx.navigation:navigation-compose` | 2.9.2 (KMP-ready) |
| Logging | `co.touchlab:kermit` + `kermit-crashlytics` | 2.1.0 |
| Map | `org.maplibre.gl:android-sdk` | 13.0.1 |
| Images | `io.coil-kt.coil3:coil-compose` | 3.4.0 |
| Push | Firebase BOM | 34.10.0 |
| WorkManager | `androidx.work:work-runtime-ktx` | 2.11.1 |
| Serialization | `kotlinx-serialization-json` | 1.7.3 |
| Testing | Turbine 1.2.1, JUnit5 6.0.3, Ktor MockEngine |
| Kotlin | 2.3.20 | AGP 8.13.2 |

**Timber is Android-only — DO NOT use it in shared/. Always use Kermit.**
Usage: `Logger.withTag("WM/News").i { "loaded $count items" }`

---

## Navigation

JetBrains KMP-ready Navigation Compose (`org.jetbrains.androidx.navigation:navigation-compose`).
Routes are `@Serializable` data classes/objects in `composeApp/navigation/Routes.kt`.
FCM push tap → deep link → NavController.navigate(route).

```kotlin
@Serializable data object NewsRoute
@Serializable data object MarketsRoute
@Serializable data object MapRoute
@Serializable data object ConflictsRoute
@Serializable data object AlertsRoute
@Serializable data class NewsDetailRoute(val itemId: String)
@Serializable data class MarketDetailRoute(val symbol: String)
@Serializable data class ConflictDetailRoute(val eventId: String)
@Serializable data class CountryDetailRoute(val isoCode: String)
```

---

## 5-Tab Navigation

```
╔════════╦═════════╦════════╦══════════╦══════════╗
║  🗺️   ║   📰   ║   📈   ║    ⚔️    ║   🔔    ║
║  Map   ║  News   ║ Markets║ Conflicts║  Alerts  ║
╚════════╩═════════╩════════╩══════════╩══════════╝
```

- **Map** — MapLibre world map, 3 CRITICAL layers (Phase 1), layer toggle bottom sheet
- **News** — 15 category feeds, AI brief card, offline-first, pull-to-refresh
- **Markets** — Index tickers, crypto top 20, commodities, sparklines (Yahoo Finance direct)
- **Conflicts** — GDELT/ACLED events, country risk cards
- **Alerts** — FCM push rule builder, notification history (rules stored in SQLDelight)

---

## Data Sources

### Backend Architecture
```
Mobile App
   │
   ├──▶ Vercel Edge REST   https://worldmonitor.app/api/*
   │       Returns JSON. Zero API keys needed for basic operation.
   │
   └──▶ Railway WebSocket  wss://relay.worldmonitor.app
           PRIMARY real-time stream. Carries markets, alerts, conflicts, positions.
           Auth: RELAY_SHARED_SECRET header (treat as credential — never log it).
```

### Free / No-Auth APIs (direct from app when useful)
| Source | Data |
|---|---|
| GDELT | Global conflict/event intelligence (`api.gdeltproject.org`) |
| Yahoo Finance | Stock/crypto/commodities (`query1.finance.yahoo.com`) |
| Weather.gov NWS | US weather alerts |
| World Bank | Economic indicators (`api.worldbank.org/v2`) |
| 435+ RSS feeds | News (all categories, proxied via Vercel relay) |

### Optional API Keys (enhanced features, stored in EncryptedSharedPreferences)
Groq (AI summaries), Finnhub (markets), CoinGecko, EIA, FRED, AviationStack, ICAO, ACLED, UCDP, AISStream, OpenSky, OTX, AbuseIPDB, NASA FIRMS, Cloudflare, Telegram OSINT.
**Keys are NEVER in BuildConfig.** Always EncryptedSharedPreferences.

---

## SQLDelight Schema (4 tables, Phase 1)

```sql
CREATE TABLE news_item (
    id TEXT PRIMARY KEY, title TEXT NOT NULL, summary TEXT NOT NULL,
    source TEXT NOT NULL, category TEXT NOT NULL, published_at INTEGER NOT NULL,
    country_iso TEXT, image_url TEXT,
    severity TEXT NOT NULL DEFAULT 'NORMAL', fetched_at INTEGER NOT NULL
);
CREATE TABLE market_ticker (
    symbol TEXT PRIMARY KEY, exchange TEXT NOT NULL, price REAL NOT NULL,
    change_pct REAL NOT NULL, asset_type TEXT NOT NULL, updated_at INTEGER NOT NULL
);
CREATE TABLE conflict_event (
    id TEXT PRIMARY KEY, lat REAL NOT NULL, lon REAL NOT NULL,
    event_type TEXT NOT NULL, fatalities INTEGER NOT NULL DEFAULT 0,
    country TEXT NOT NULL, date INTEGER NOT NULL, source TEXT NOT NULL,
    actors_json TEXT NOT NULL, fetched_at INTEGER NOT NULL
);
CREATE TABLE alert_rule (
    id TEXT PRIMARY KEY, type TEXT NOT NULL, name TEXT NOT NULL,
    config_json TEXT NOT NULL, enabled INTEGER NOT NULL DEFAULT 1,
    created_at INTEGER NOT NULL, last_fired INTEGER
);
```

All inserts use `INSERT OR REPLACE` — constraint conflicts are silent and correct by design.

---

## Offline Cache (NetworkBoundResource<T>)

One base class implements stale-while-revalidate for all repositories:
```
Subclass overrides: fetch(), save(T), load(): Flow<T>, ttlMs: Long

Emission sequence:
  1. Emit cached value immediately (if any exists)
  2. If stale → fetch() → save() → re-emit fresh
  3. If empty → fetch() → save() → emit or WorldMonitorError
  4. Network failure + cache exists → serve stale + emit offline indicator
  5. Network failure + no cache → emit WorldMonitorError.NetworkError
```

| Data | TTL | WebSocket | .sample() |
|---|---|---|---|
| Breaking news | 2 min | — | — |
| Market tickers | 30 sec | ✅ foreground | sample(300ms) |
| Conflict events | 5 min | — | — |
| Flight/ship positions | real-time only | ✅ always | sample(300ms) |
| Country risk index | 1 hour | — | — |
| Alert flows | — | ✅ always | **NO — every alert must fire** |

---

## WebSocket Client (PRIMARY real-time)

```kotlin
// shared/data/remote/WorldMonitorWebSocketClient.kt
// JSON frames (Phase 1 — binary Protobuf deferred to Phase 2, see TODOS.md TODO-001)
// Reconnect: retryWhen { cause, attempt -> cause is IOException && attempt < 10 }
// All decode: wrapped in runCatching { Json.decodeFromString<T>(...) } — never naked
// Market + position flows: .sample(300.milliseconds)
// Alert flows: NO .sample() — every alert must be delivered
```

---

## Push Notifications (FCM)

| Channel ID | Priority | Bypass DND |
|---|---|---|
| `breaking_news` | HIGH | No |
| `military_escalation` | MAX | **Yes** |
| `market_alert` | DEFAULT | No |
| `disaster_alert` | HIGH | No |
| `cyber_alert` | HIGH | No |

`MILITARY_ESCALATION` is the only channel that bypasses DND. It shows immediately (foreground + background), never routed through WorkManager.
All other channels: WorkManager expedited task → NotificationManager.

---

## Map Performance (Critical)

**MapViewModel** enforces a hard 2,000-feature ceiling before emitting to MapLibre:
```kotlin
val bounded = allFeatures
    .sortedByDescending { it.severity.ordinal }  // most critical always shown
    .take(MAX_MAP_FEATURES)  // = 2_000
// Firebase: if (allFeatures.size > MAX_MAP_FEATURES) analytics.logEvent("map_feature_truncated", ...)
```

Phase 1 layers (default ON): conflict events, disaster markers, breaking news pins.
MapLibre native GeoJSON clustering for dense areas.
Pause WebSocket position consumption when map tab not visible (lifecycle-aware).

---

## Testing Strategy (Phase 1)

**No Compose screenshot tests. No Maestro E2E.** Those are Phase 2.

Phase 1 test layers:
1. **Unit tests (JUnit5 + coroutines-test):**
   - `NetworkBoundResource` — fresh / stale / empty / network-failure branches
   - All UseCases — success + WorldMonitorError propagation
   - `WorldMonitorApiClient` — Ktor MockEngine (success, timeout, 429)
   - `WorldMonitorWebSocketClient` — MockEngine (connect, JSON decode, malformed frame → runCatching)
   - `WorldMonitorError` mapping from exception types

2. **ViewModel tests (Turbine):**
   - All 5 ViewModels: Loading→Success, Loading→Error, pull-to-refresh cycle
   - `MapViewModel`: feature ceiling assertion
   - `AlertsViewModel`: create/delete rule state transitions

Run tests:
```bash
./gradlew :shared:jvmTest                    # fast, no Android SDK needed
./gradlew :shared:jacocoJvmTestReport        # coverage report → build/reports/jacoco/
./gradlew :composeApp:test                   # Android unit tests
```

---

## Build Commands

```bash
./gradlew :composeApp:assembleDebug          # build debug APK
./gradlew :composeApp:assembleRelease        # build release APK (needs signing config)
./gradlew :shared:jvmTest                   # run shared unit tests (no Android SDK)
./gradlew :shared:allTests                  # all targets
./gradlew :shared:jacocoJvmTestReport       # coverage
```

---

## Logging Convention

```kotlin
// Pattern for all shared/ code:
Logger.withTag("WM/News").i { "loaded $count items" }
Logger.withTag("WM/WS").w(e) { "decode failed, skipping frame" }
Logger.withTag("WM/Map").d { "truncated to 2000 features (was $total)" }

// Tags: WM/News, WM/Markets, WM/Map, WM/Conflicts, WM/Alerts, WM/WS, WM/DB, WM/Push
// Debug builds: LogcatWriter (verbose)
// Release builds: CrashlyticsLogWriter (warnings+errors only, correlated with crash reports)
// Wired in WorldMonitorApp.startKoin{}
```

---

## Phase Roadmap

### Phase 1 — Android MVP (3 months) ← CURRENT
Month 1: KMP scaffold + Ktor + SQLDelight + Koin + NetworkBoundResource
Month 2: News tab, Markets tab, Map tab (3 layers), WorldMonitorError wired everywhere
Month 3: FCM push + Conflicts tab + Alerts tab + Tests + Play Store submission

### Phase 2 — Android Feature Complete (Months 4–7)
- Full 45-layer map (progressive layer groups)
- Maritime/AIS WebSocket tracking
- Military flight tracker
- Wire/Protobuf activation (see TODOS.md TODO-001 — must confirm relay frame format first)
- Certificate pinning on relay (see TODOS.md TODO-002)
- Glance home screen widgets (see TODOS.md TODO-003 — uses DataStore, NOT SQLDelight directly)
- Country Intelligence Index (12-signal composite)
- FRED + World Bank economic explorer
- AI chat (Groq/Ollama via existing /api/ai endpoint)
- Cyber threat intelligence panel
- Compose screenshot tests + Maestro E2E

### Phase 3 — iOS (Months 8–12)
- Uncomment `iosApp/` and `iosMain` source sets in `shared/build.gradle.kts`
- Audit `shared/` for Android-leaked APIs (add iosMain actual implementations)
- SwiftUI shell in `iosApp/` (already scaffolded by KMP Wizard)
- KMP ViewModel → Swift `@StateObject` bridge
- MapLibre Native iOS (same tile server config as Android)
- APNs push (reuses shared alert rule system)
- TestFlight beta → App Store

---

## Decisions Made (do not re-litigate without good reason)

| Decision | Choice | Why |
|---|---|---|
| Real-time transport | WebSocket (Railway relay) | Stay compatible with existing BE; zero new backend work needed. SSE dropped. |
| DI framework | Koin 4.x, modules in commonMain | No annotation processing; KMP-native |
| Koin startup | androidMain `Application.startKoin{}` only | commonMain cannot hold platform context |
| Logging | Kermit (not Timber) | Timber is Android-only; can't go in shared/ |
| Wire/Protobuf | Deferred to Phase 2, JSON-first | Relay frame format unconfirmed; relative path `../../proto` breaks multi-machine builds |
| SSE | Dropped | No new Vercel endpoints needed; WebSocket is already running |
| Repository pattern | `NetworkBoundResource<T>` base class | DRY — same 3-step pipeline would be duplicated 4x otherwise |
| Error types | `sealed WorldMonitorError` hierarchy | Type-safe error handling and testable; `String?` is untestable |
| Navigation | JetBrains Navigation Compose KMP | `@Serializable` type-safe routes; FCM deep links work |
| Map OOM | 2000-feature ceiling in `MapViewModel` | Prevents OOM before MapLibre gets the data; sort by severity so critical events survive truncation |
| WS back-pressure | `.sample(300ms)` on market+position flows | Prevents burst back-pressure; 300ms is imperceptible to user |
| Alert flows | NO `.sample()` | Every alert must be delivered; sampling would silently drop alerts |
| Test scope (Phase 1) | Unit + ViewModel/Turbine + MockEngine only | Screenshot tests + Maestro too slow to maintain on a fast-moving MVP |

---

## Critical Implementation Rules

1. **Never use Timber in shared/.** Always Kermit.
2. **Always `koinViewModel<T>()`** in Compose screens. Never `get()` or `inject()`.
3. **All WebSocket frame decodes must use `runCatching`**. Naked `Json.decodeFromString` throws on malformed frames and crashes the collection loop.
4. **`INSERT OR REPLACE` for all SQLDelight inserts** — constraint conflicts are correct by design.
5. **MapViewModel must enforce `take(2000)`** before emitting to MapLibre. Never pass raw feature list.
6. **Alert flows must NOT have `.sample()`**. Market and position flows MUST have `.sample(300ms)`.
7. **API keys in EncryptedSharedPreferences only.** Never BuildConfig, never Logcat, never shipped in source.
8. **`RELAY_SHARED_SECRET` is a credential.** Never log it. Send as a WebSocket header, not a query param.
9. **`WorldMonitorError` hierarchy, not `String?`** — UiState.Error always carries a typed error.
10. **iOS targets are commented out** in `shared/build.gradle.kts` — intentional, activate in Phase 3.

---

## Verification Checklist (Phase 1 Complete)

```
□ Web app + mobile show same top headlines within 30s of each other
□ WebSocket positions update on map within 5s of web version
□ Kill app → reopen → news loads from SQLDelight before network (cold cache)
□ MILITARY_ESCALATION push appears on locked screen (bypasses DND)
□ Map renders 3 layers without ANR on minSdk 26 device
□ MapViewModel truncates >2000 features (verified by unit test)
□ Dark mode system toggle respected immediately (no restart)
□ WorldMonitorError.NetworkError shown in UI — not a crash — on simulated timeout
□ Kermit WM/-tagged logs visible in Logcat on debug build
□ All 5 notification channels visible in Android Settings → App Notifications
□ FCM push tap opens correct Navigation route (deep link works)
□ Alert rule created → survives app kill → push fires on match
□ ./gradlew :shared:jvmTest passes with coverage report
```

---

## Reference — Web App

The web app lives in a separate repo: https://github.com/koala73/worldmonitor
- `proto/` — 92 proto definitions (Wire activation in Phase 2)
- `src/components/` — 86 panel classes (feature reference for mobile)
- `api/*.js` — Vercel Edge Function endpoints (mobile API contract)
- `src/config/feeds.ts` — 435 RSS feed definitions
- `scripts/ais-relay.cjs` — Railway relay WebSocket service code
- `ARCHITECTURE.md` — full system design

Local web dev: `git clone https://github.com/koala73/worldmonitor && npm install && npm run dev`

---

## Deferred Work

See [TODOS.md](TODOS.md) for full context on:
- **TODO-001** — Wire/Protobuf activation + relay frame format investigation
- **TODO-002** — Certificate pinning for Railway relay WebSocket
- **TODO-003** — Glance widget architecture (WorkManager → DataStore → Glance, NOT SQLDelight directly)
