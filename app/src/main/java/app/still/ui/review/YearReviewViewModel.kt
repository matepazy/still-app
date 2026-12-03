package app.still.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.still.data.settings.AppCategory
import app.still.data.usage.UsageRepository
import app.still.domain.model.StatisticsPeriod
import app.still.domain.model.StatisticsRange
import app.still.domain.review.YearReview
import app.still.domain.review.YearReviewBuilder
import app.still.domain.statistics.StatisticsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

sealed interface YearReviewState {
    data object Loading : YearReviewState
    data object Empty : YearReviewState
    data class Ready(val review: YearReview) : YearReviewState
    data class Error(val message: String) : YearReviewState
}

class YearReviewViewModel(
    private val repository: UsageRepository,
    private val overrides: Map<String, AppCategory>,
    private val year: Int,
) : ViewModel() {
    private val _state = MutableStateFlow<YearReviewState>(YearReviewState.Loading)
    val state: StateFlow<YearReviewState> = _state

    init { load() }

    fun load() {
        _state.value = YearReviewState.Loading
        viewModelScope.launch {
            runCatching {
                val today = LocalDate.now()
                val yearEnd = LocalDate.of(year, 12, 31)
                val end = if (today.isBefore(yearEnd)) today else yearEnd
                val range = StatisticsRange(LocalDate.of(year, 1, 1), end)
                // The following morning completes a usage day that crosses midnight.
                val window = if (end.isBefore(today)) StatisticsRange(range.start, end.plusDays(1)) else range
                val days = repository.statisticsDays(window)
                withContext(Dispatchers.Default) {
                    val summary = StatisticsCalculator.calculate(range, days, emptyList(),
                        { packageName -> overrides[packageName] ?: repository.categoryFor(packageName) },
                        StatisticsPeriod.Custom)
                    YearReviewBuilder.build(year, today, summary)
                }
            }.onSuccess { review ->
                _state.value = review?.let(YearReviewState::Ready) ?: YearReviewState.Empty
            }.onFailure {
                _state.value = YearReviewState.Error(it.message ?: "Your year couldn't be loaded.")
            }
        }
    }

    class Factory(
        private val repository: UsageRepository,
        private val overrides: Map<String, AppCategory>,
        private val year: Int,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = YearReviewViewModel(repository, overrides, year) as T
    }
}
