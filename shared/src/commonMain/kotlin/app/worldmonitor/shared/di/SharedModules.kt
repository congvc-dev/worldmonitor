package app.worldmonitor.shared.di

import app.worldmonitor.shared.data.local.DatabaseDriverFactory
import app.worldmonitor.shared.data.local.WorldMonitorDatabase
import app.worldmonitor.shared.data.remote.WorldMonitorApiClient
import app.worldmonitor.shared.data.remote.WorldMonitorWebSocketClient
import app.worldmonitor.shared.data.repository.AlertsRepository
import app.worldmonitor.shared.data.repository.ConflictRepository
import app.worldmonitor.shared.data.repository.MarketsRepository
import app.worldmonitor.shared.data.repository.NewsRepository
import app.worldmonitor.shared.domain.usecase.GetAlertsUseCase
import app.worldmonitor.shared.domain.usecase.GetConflictEventsUseCase
import app.worldmonitor.shared.domain.usecase.GetMarketTickersUseCase
import app.worldmonitor.shared.domain.usecase.GetTopStoriesUseCase
import app.worldmonitor.shared.domain.usecase.SubscribeLiveDataUseCase
import app.worldmonitor.shared.presentation.alerts.AlertsViewModel
import app.worldmonitor.shared.presentation.conflicts.ConflictsViewModel
import app.worldmonitor.shared.presentation.map.MapViewModel
import app.worldmonitor.shared.presentation.markets.MarketsViewModel
import app.worldmonitor.shared.presentation.news.NewsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val sharedNetworkModule = module {
    single { WorldMonitorApiClient() }
    single { WorldMonitorWebSocketClient() }
}

val sharedDatabaseModule = module {
    single { get<DatabaseDriverFactory>().createDriver() }
    single { WorldMonitorDatabase(get()) }
}

val sharedRepositoryModule = module {
    single { NewsRepository(get(), get()) }
    single { MarketsRepository(get(), get(), get()) }
    single { ConflictRepository(get(), get()) }
    single { AlertsRepository(get(), get()) }
}

val sharedUseCaseModule = module {
    factory { GetTopStoriesUseCase(get()) }
    factory { GetMarketTickersUseCase(get()) }
    factory { GetConflictEventsUseCase(get()) }
    factory { GetAlertsUseCase(get()) }
    factory { SubscribeLiveDataUseCase(get(), get()) }
}

val sharedViewModelModule = module {
    viewModel { NewsViewModel(get()) }
    viewModel { MarketsViewModel(get(), get()) }
    viewModel { MapViewModel(get()) }
    viewModel { ConflictsViewModel(get()) }
    viewModel { AlertsViewModel(get()) }
}

fun sharedModules() = listOf(
    sharedNetworkModule,
    sharedDatabaseModule,
    sharedRepositoryModule,
    sharedUseCaseModule,
    sharedViewModelModule
)
