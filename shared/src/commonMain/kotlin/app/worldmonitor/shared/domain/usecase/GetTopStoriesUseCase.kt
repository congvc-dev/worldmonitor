package app.worldmonitor.shared.domain.usecase

import app.worldmonitor.shared.data.repository.NewsRepository
import app.worldmonitor.shared.domain.model.NewsItem
import kotlinx.coroutines.flow.Flow

class GetTopStoriesUseCase(private val newsRepository: NewsRepository) {
    operator fun invoke(category: String = "all"): Flow<Result<List<NewsItem>>> =
        newsRepository.getTopStories(category)
}
