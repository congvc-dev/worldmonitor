# WorldMonitor Mobile

Android-first Kotlin Multiplatform (KMP) mobile app for [worldmonitor.app](https://worldmonitor.app) — a real-time global intelligence dashboard aggregating 30+ data sources: news, markets, conflict events, aviation, maritime, cyber, climate, and AI analysis.

---

## Architecture

```
composeApp/          → Android shell (Jetpack Compose + Navigation3)
shared/              → KMP business logic (commonMain, androidMain, iosMain)
iosApp/              → iOS scaffold — Phase 3 activation
```

### Clean Architecture + MVI + StateFlow

```
Compose UI
  collectAsStateWithLifecycle()
  dispatch UiIntent
      │
      ▼
KMP ViewModel (lifecycle-viewmodel-KMP 2.8+)
  emits UiState via StateFlow
      │
      ▼
Domain — UseCases + sealed WorldMonitorError
      │
      ▼
Data Layer
  ├─ NetworkBoundResource<T>  ← DRY stale-while-revalidate base
  ├─ Ktor HTTP    →  worldmonitor.app/api/*   (REST/JSON)
  ├─ Ktor WS     →  relay.worldmonitor.app   (WebSocket — PRIMARY real-time)
  │                   └─ .sample(300ms) on market + position flows
  │                   └─ NO sampling on alert flows
  └─ SQLDelight  →  local SQLite (offline cache)
```

### DI (Koin 4.x)
```
commonMain:  shared/di/SharedModules.kt   declares Koin modules
androidMain: WorldMonitorApp : Application { startKoin { modules(...) } }
Compose UI:  val vm = koinViewModel<NewsViewModel>()   ← NEVER get()/inject()
```

---

## 5-Tab Navigation

```
╔════════╦═════════╦════════╦══════════╦══════════╗
║  🗺️   ║   📰   ║   📈   ║    ⚔️    ║   🔔    ║
║  Map   ║  News   ║ Markets║ Conflicts║  Alerts  ║
╚════════╩═════════╩════════╩══════════╩══════════╝
```

Navigation3 + `@Serializable` type-safe routes. FCM push tap → deep link → `worldmonitor://open` → correct tab.

---

## Key Libraries

| Concern | Library |
|---|---|
| HTTP | Ktor 3.x client (commonMain) |
| WebSocket | Ktor WS plugin — PRIMARY real-time |
| Local DB | SQLDelight 2.x + coroutines extensions |
| DI | Koin 4.x |
| State/ViewModel | lifecycle-viewmodel-KMP 2.8+ |
| Map | MapLibre Android SDK |
| Images | Coil 3 (KMP-ready) |
| Push | Firebase FCM + Crashlytics |
| Serialization | kotlinx.serialization (JSON, Phase 1) |
| Navigation | Navigation3 (@Serializable routes) |
| Logging | Kermit (KMP Timber replacement) |
| DateTime | kotlinx-datetime |
| Testing | JUnit5 + Turbine + Ktor MockEngine |

---

## Quick Start

### Prerequisites
- Android Studio Iguana (2023.2.1) or later
- JDK 17+
- Android SDK 35 (minSdk 26 — covers 96% of devices)

### Build
```bash
./gradlew :composeApp:assembleDebug
```

### Run Tests
```bash
./gradlew :shared:allTests
./gradlew :composeApp:test
```

### First-time Firebase setup
1. Create a Firebase project at [console.firebase.google.com](https://console.firebase.google.com)
2. Add Android app with package `app.worldmonitor.android`
3. Download `google-services.json` → place in `composeApp/`
4. Enable FCM, Crashlytics, Analytics

---

## Data Sources

### Free / No-Auth (work immediately)
| Source | Data |
|---|---|
| GDELT | Global conflict/event intelligence |
| Yahoo Finance | Stock/commodity/crypto |
| Weather.gov NWS | US weather alerts |
| World Bank | Economic indicators |
| 435+ RSS feeds | News (all categories via Vercel relay) |

### Optional API Keys (enhanced features)
See `.env.example` in the web repo for the full list: Groq, Finnhub, EIA, FRED, AviationStack, ACLED, AISStream, OTX, NASA FIRMS, Cloudflare, and more.

---

## Notification Channels

| Channel ID | Priority | Bypass DND | Use Case |
|---|---|---|---|
| `breaking_news` | HIGH | No | Breaking global headlines |
| `military_escalation` | MAX | ✅ Yes | Critical military escalations |
| `market_alert` | DEFAULT | No | Market move thresholds |
| `disaster_alert` | HIGH | No | Natural disasters |
| `cyber_alert` | HIGH | No | Cyber threat intelligence |

---

## Offline Cache Strategy

`NetworkBoundResource<T>` — single DRY base class used by all 4 repositories:

| Data Type | TTL | WebSocket | Sampling |
|---|---|---|---|
| Breaking news | 5 min stale-while-revalidate | — | — |
| Market tickers | 1 min | ✅ foreground | sample(300ms) |
| Conflict events | 15 min | — | — |
| Alert flows | — | ✅ always | **NO sampling** |

---

## Map Performance

- **2,000-feature ceiling** enforced in `MapViewModel` — `sortedByDescending { severity }.take(2000)` before emitting to MapLibre
- Firebase event `map_feature_truncated` logged when truncation occurs
- GeoJSON cluster support for dense markers (MapLibre native)
- 3 CRITICAL layers in Phase 1: conflict events, disaster markers, news pins

---

## Error Handling

All errors flow through the typed `WorldMonitorError` sealed hierarchy:

```kotlin
sealed class WorldMonitorError {
    data class NetworkError(val cause: Throwable)
    data class ParseError(val cause: Throwable)
    data class CacheError(val cause: Throwable)
    data class WebSocketError(val cause: Throwable)
    data object OfflineError
}
```

UiState.Error holds `WorldMonitorError`, never a raw `String?`.

---

## Project Structure

```
shared/src/commonMain/kotlin/app/worldmonitor/shared/
├── data/
│   ├── model/          # DTOs: NewsDto, MarketDto, ConflictEventDto, WsMessages
│   ├── remote/
│   │   ├── WorldMonitorApiClient.kt        # Ktor REST → /api/*
│   │   └── WorldMonitorWebSocketClient.kt  # Ktor WS → relay
│   ├── local/
│   │   ├── WorldMonitorDatabase.sq         # SQLDelight schema (4 tables)
│   │   └── DatabaseDriverFactory.kt        # expect/actual
│   └── repository/
│       ├── base/NetworkBoundResource.kt    # DRY stale-while-revalidate
│       ├── NewsRepository.kt
│       ├── MarketsRepository.kt
│       ├── ConflictRepository.kt
│       └── AlertsRepository.kt
├── domain/
│   ├── model/          # NewsItem, MarketTicker, ConflictEvent, WorldMonitorError
│   └── usecase/        # GetTopStories, GetMarkets, GetConflicts, GetAlerts, SubscribeLive
├── presentation/       # 5 ViewModels with sealed UiState + UiIntent
└── di/
    └── SharedModules.kt    # Koin modules — sharedModules() aggregator
```

---

## Deferred Work

See [TODOS.md](TODOS.md) for:
- **TODO-001** — Wire/Protobuf activation (Phase 2)
- **TODO-002** — Certificate pinning for relay WebSocket (Phase 2)
- **TODO-003** — Glance home screen widget (Phase 2)

### Also deferred to Phase 2+
- Maritime/AIS WebSocket tracking (AISStream subscription required)
- Military flight tracker (OpenSky OAuth)
- AI chat integration (Groq/Ollama)
- 45-layer map (3 critical layers in Phase 1)
- Biometric lock
- 15-language i18n (Phase 1 ships English-only)

### Phase 3 — iOS
- Activate `iosApp/` SwiftUI shell (already scaffolded by KMP Wizard)
- Audit `shared/` for Android-leaked APIs
- Add `iosMain` actual implementations
- MapLibre Native iOS + APNs push

---

## Verification Checklist

```
□ npm run dev (web) and mobile show same top headlines within 30s
□ WebSocket positions update on map within 5s of web version
□ Kill app → reopen → news loads from SQLDelight before network (cold cache test)
□ MILITARY_ESCALATION push appears on locked screen
□ Map renders 3 layers without ANR on minSdk 26 device
□ MapViewModel truncates to 2000 features (test with >2000 source features)
□ Dark mode system toggle respected immediately
□ WorldMonitorError.NetworkError shown in UI (not crash) on simulated timeout
□ Kermit WM/-tagged logs visible in Logcat on debug build
□ All 5 notification channels visible in Android Settings → App Notifications
□ FCM push tap opens correct Navigation3 route (deep link works)
□ Alert rule created → appears in list → survives app kill
```
