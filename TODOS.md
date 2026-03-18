# TODOS

Deferred work captured during engineering review (2026-03-17).
Each item has context enough for a future developer to pick up cold.

---

## TODO-001: Activate Wire/Protobuf (Phase 2 prerequisite)

**What:** Set up Wire (Square) for Protobuf decoding of Railway WebSocket relay frames.

**Why:** The Railway relay may send binary Protobuf frames for flight/ship positions. If it does,
we need Wire to decode the 92 proto definitions from the worldmonitor web repo. Phase 1 uses JSON
only (deferred because the frame format was unconfirmed and the relative srcDir path
`../../proto` would break builds on machines where repos aren't cloned as siblings).

**Pros:** Full fidelity decoding of relay data; smaller wire format; type-safe generated classes.

**Cons:** Build complexity; requires stable proto/ dir path (git submodule or file:// local path).

**Context:**
- First, confirm the Railway relay frame format: connect with wscat and inspect frames.
  - If JSON: Wire is not needed. Keep JSON + kotlinx.serialization.
  - If binary Protobuf: proceed with Wire setup.
- Wire setup: `wire { sourcePath { srcDir("path/to/proto") }; kotlin { } }` in shared/build.gradle.kts
- ALL `.parseFrom()` calls MUST be wrapped in `runCatching {}` — naked calls throw on malformed input
  and the relay may send partial/malformed frames during reconnect windows.
- Consider a git submodule at `proto/` pointing at the worldmonitor web repo's proto directory
  to avoid the relative path problem.

**Depends on:** Phase 1 completion; relay frame format investigation spike (~30 min).

---

## TODO-002: Certificate Pinning for Railway WebSocket Relay

**What:** Add OkHttp `CertificatePinner` for `relay.worldmonitor.app` in the Android HTTP client.

**Why:** The relay streams sensitive real-time intelligence data (conflict events, flight positions,
maritime tracking). Users of this app are in high-risk situations (travel, monitoring active
conflicts). A MITM attack on a compromised network would be silent without pinning. The
`RELAY_SHARED_SECRET` header authenticates the server's *intent* but not its identity.

**Pros:** Prevents MITM on compromised networks; important for a security-conscious user base.

**Cons:** If the relay's certificate rotates and an app update is delayed, users get disconnected.
Requires OkHttp-specific implementation (androidMain actual, not commonMain).

**Context:**
- Add in androidMain's OkHttp engine configuration, not in commonMain's Ktor client config
- Include a bypass for debug builds (`BuildConfig.DEBUG`) to avoid blocking local dev
- Set a calendar reminder to update the pin hash when the cert is due to rotate
- OkHttp docs: https://square.github.io/okhttp/features/https/#certificate-pinning
- Pin format: `sha256/BASE64_HASH` — get the hash from:
  `openssl s_client -connect relay.worldmonitor.app:443 | openssl x509 -pubkey -noout | openssl pkey -pubin -outform der | openssl dgst -sha256 -binary | base64`

**Depends on:** Phase 1 completion; relay domain must be stable/final.

---

## TODO-003: Glance Home Screen Widget (Phase 2 Delight)

**What:** 2×2 home screen widget showing top 3 breaking headlines with severity color coding.

**Why:** This is the primary mobile-over-web advantage for a "glance intelligence" product. Users
checking situational awareness shouldn't need to open the app. A locked-screen widget with
live conflict/alert status is a genuine differentiator.

**Pros:** High perceived value; drives DAU; showcases real-time data advantage.

**Cons:** Non-trivial architecture: Glance widgets run in a separate process from the main app.

**Context:**
⚠️ IMPORTANT ARCHITECTURE NOTE: Glance widgets CANNOT directly access SQLDelight.
SQLDelight opens a database connection tied to the app process. The widget process is separate.
The correct data flow is:

  NewsRepository (SQLDelight) → WorkManager periodic task
      → writes top 3 headlines to DataStore (androidx.datastore:datastore-preferences)
      → GlanceAppWidget reads from DataStore via collectAsState()

Required additions:
- `com.google.android.libraries.mapsplatform:maps-compose` is NOT needed for widgets
- `androidx.glance:glance-appwidget` dependency in composeApp
- A `HeadlineWidgetWorker` (WorkManager, periodic 15-min interval) that queries
  NewsRepository and writes to DataStore
- `HeadlineGlanceWidget` that reads DataStore and renders with Glance Composables
- Severity color: CRITICAL=Red, HIGH=Orange, NORMAL=system default

**Depends on:** Phase 1 News tab (SQLDelight news_item table + NewsRepository) must be complete.
