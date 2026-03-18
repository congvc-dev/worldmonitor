package app.worldmonitor.shared.data.local

import app.cash.sqldelight.db.SqlDriver

/**
 * Platform-specific database driver factory.
 *
 * Android actual: DatabaseDriverFactory(context: android.content.Context)
 *   → AndroidSqliteDriver backed by the app's SQLite
 * iOS actual: DatabaseDriverFactory()
 *   → NativeSqliteDriver for the iOS sandbox Documents dir
 *
 * Wired in Koin androidModule:
 *   single { DatabaseDriverFactory(androidContext()) }
 */
expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}
