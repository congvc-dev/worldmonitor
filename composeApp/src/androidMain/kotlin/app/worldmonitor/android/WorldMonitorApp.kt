package app.worldmonitor.android

import android.app.Application
import app.worldmonitor.android.notifications.NotificationChannels
import app.worldmonitor.shared.data.local.DatabaseDriverFactory
import app.worldmonitor.shared.di.sharedModules
import co.touchlab.kermit.Logger
import co.touchlab.kermit.crashlytics.CrashlyticsLogWriter
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import org.koin.dsl.module

class WorldMonitorApp : Application() {

    override fun onCreate() {
        super.onCreate()

        NotificationChannels.createAll(this)

        // Configure Kermit logging
        if (BuildConfig.DEBUG) {
            // LogcatWriter is default in debug
            Logger.setLogWriters(co.touchlab.kermit.LogcatWriter())
        } else {
            // CrashlyticsLogWriter in release
            Logger.setLogWriters(CrashlyticsLogWriter())
        }
        Logger.withTag("WM/App").i { "WorldMonitor starting — version ${BuildConfig.VERSION_NAME}" }

        // Android-specific Koin module (provides DatabaseDriverFactory with context)
        val androidModule = module {
            single { DatabaseDriverFactory(androidContext()) }
        }

        startKoin {
            androidLogger(if (BuildConfig.DEBUG) Level.DEBUG else Level.ERROR)
            androidContext(this@WorldMonitorApp)
            modules(androidModule + sharedModules())
        }
    }
}
