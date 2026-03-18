package app.worldmonitor.shared.domain.usecase

import app.worldmonitor.shared.data.repository.ConflictRepository
import app.worldmonitor.shared.domain.model.ConflictEvent
import kotlinx.coroutines.flow.Flow

class GetConflictEventsUseCase(private val conflictRepository: ConflictRepository) {
    operator fun invoke(country: String? = null): Flow<Result<List<ConflictEvent>>> =
        conflictRepository.getConflictEvents(country)
}
