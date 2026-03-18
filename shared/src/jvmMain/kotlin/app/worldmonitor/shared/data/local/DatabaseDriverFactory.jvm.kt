package app.worldmonitor.shared.data.local

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver

/**
 * JVM (desktop / CI jvmTest) actual for DatabaseDriverFactory.
 * Uses an in-memory SQLite database — sufficient for unit tests.
 */
actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        WorldMonitorDatabase.Schema.create(driver)
        return driver
    }
}
