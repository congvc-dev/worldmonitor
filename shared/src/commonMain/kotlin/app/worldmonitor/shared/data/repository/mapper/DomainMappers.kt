package app.worldmonitor.shared.data.repository.mapper

import app.worldmonitor.shared.data.model.ConflictEventDto
import app.worldmonitor.shared.data.model.MarketDto
import app.worldmonitor.shared.data.model.NewsDto
import app.worldmonitor.shared.domain.model.AssetType
import app.worldmonitor.shared.domain.model.ConflictEvent
import app.worldmonitor.shared.domain.model.MarketTicker
import app.worldmonitor.shared.domain.model.NewsItem
import app.worldmonitor.shared.domain.model.Severity

// ── News ────────────────────────────────────────────────────────────────────

fun NewsDto.toDomain(): NewsItem = NewsItem(
    id = id,
    title = title,
    summary = summary,
    source = source,
    category = category,
    publishedAt = publishedAt,
    countryIso = countryIso,
    imageUrl = imageUrl,
    severity = severity.toSeverity()
)

// ── Market ───────────────────────────────────────────────────────────────────

fun MarketDto.toDomain(): MarketTicker = MarketTicker(
    symbol = symbol,
    exchange = exchange,
    price = price,
    changePct = changePct,
    assetType = assetType.toAssetType(),
    updatedAt = updatedAt
)

// ── Conflict ─────────────────────────────────────────────────────────────────

fun ConflictEventDto.toDomain(): ConflictEvent = ConflictEvent(
    id = id,
    lat = lat,
    lon = lon,
    eventType = eventType,
    fatalities = fatalities,
    country = country,
    date = date,
    source = source,
    actors = actors,
    severity = when {
        fatalities >= 100 -> Severity.CRITICAL
        fatalities >= 25  -> Severity.HIGH
        fatalities >= 1   -> Severity.NORMAL
        else              -> Severity.LOW
    }
)

// ── Helpers ──────────────────────────────────────────────────────────────────

fun String.toSeverity(): Severity = when (uppercase()) {
    "CRITICAL" -> Severity.CRITICAL
    "HIGH"     -> Severity.HIGH
    "LOW"      -> Severity.LOW
    else       -> Severity.NORMAL
}

fun String.toAssetType(): AssetType = when (uppercase()) {
    "INDEX"     -> AssetType.INDEX
    "CRYPTO"    -> AssetType.CRYPTO
    "COMMODITY" -> AssetType.COMMODITY
    "FOREX"     -> AssetType.FOREX
    else        -> AssetType.STOCK
}
