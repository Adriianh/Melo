package com.github.adriianh.melo.ui.wrapped

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.core.domain.usecase.stats.GetWrappedSummaryUseCase
import com.github.adriianh.melo.util.AccentColorExtractor
import com.github.adriianh.melo.util.AccentPalette
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WrappedUiState(
    val year: Int,
    val isLoading: Boolean = true,
    val summary: WrappedSummary? = null,
    val palette: WrappedPalette = WrappedPalette.default,
)

class WrappedViewModel(
    private val year: Int,
    private val getWrappedSummaryUseCase: GetWrappedSummaryUseCase,
    private val paletteExtractor: suspend (String?) -> AccentPalette,
) : ViewModel() {
    constructor(
        year: Int,
        getWrappedSummaryUseCase: GetWrappedSummaryUseCase,
        httpClient: HttpClient,
    ) : this(
        year = year,
        getWrappedSummaryUseCase = getWrappedSummaryUseCase,
        paletteExtractor = { url -> AccentColorExtractor.fromImageUrl(url, httpClient, isDarkMode = true) },
    )

    private val _uiState = MutableStateFlow(WrappedUiState(year = year))
    val uiState: StateFlow<WrappedUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val summary = runCatching { getWrappedSummaryUseCase(year) }.getOrNull()
            _uiState.update { it.copy(isLoading = false, summary = summary) }
            if (summary != null) {
                val seed =
                    runCatching { paletteExtractor(summary.heroArtworkUrl) }
                        .getOrDefault(AccentColorExtractor.fallback)
                _uiState.update { it.copy(palette = WrappedPalette.fromSeed(seed)) }
            }
        }
    }
}

internal fun shouldDisableWrappedAutoAdvance(
    reduceMotionSetting: Boolean,
    systemPrefersReducedMotion: Boolean,
    isScreenReaderEnabled: Boolean,
): Boolean = reduceMotionSetting || systemPrefersReducedMotion || isScreenReaderEnabled
