package com.masar.app.ui.tv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masar.app.data.local.UserPreferencesRepository
import com.masar.app.data.repository.LiveTvRepository
import com.masar.app.domain.model.Country
import com.masar.app.domain.model.SupportedCountries
import com.masar.app.domain.model.TvChannel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LiveTvUiState(
    val selectedCountry: Country = SupportedCountries.SAUDI_ARABIA,
    val selectedCategory: String = ALL_CATEGORIES,
    val channels: List<TvChannel> = emptyList(),
    val isLoading: Boolean = true,
    val errorArabic: String? = null
) {
    val categories: List<String>
        get() = listOf(ALL_CATEGORIES) + channels.map { it.categoryArabic }.distinct()

    val filteredChannels: List<TvChannel>
        get() = if (selectedCategory == ALL_CATEGORIES) channels
        else channels.filter { it.categoryArabic == selectedCategory }

    companion object {
        const val ALL_CATEGORIES = "الكل"
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class LiveTvViewModel(
    private val repository: LiveTvRepository,
    private val preferences: UserPreferencesRepository,
    initialCountryCode: String
) : ViewModel() {

    private val _countryCode = MutableStateFlow(SupportedCountries.fromCode(initialCountryCode).code)
    private val _uiState = MutableStateFlow(
        LiveTvUiState(selectedCountry = SupportedCountries.fromCode(initialCountryCode))
    )
    val uiState: StateFlow<LiveTvUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _countryCode.flatMapLatest { code ->
                repository.observeChannels(code)
            }.collect { list ->
                _uiState.update {
                    it.copy(
                        channels = list,
                        isLoading = if (list.isNotEmpty()) false else it.isLoading,
                        errorArabic = if (list.isNotEmpty()) null else it.errorArabic
                    )
                }
            }
        }
        refreshCountry(_countryCode.value, force = false)
    }

    fun selectCountry(country: Country) {
        if (_countryCode.value == country.code) return
        _countryCode.value = country.code
        _uiState.update {
            it.copy(
                selectedCountry = country,
                selectedCategory = LiveTvUiState.ALL_CATEGORIES,
                isLoading = true,
                errorArabic = null
            )
        }
        refreshCountry(country.code, force = false)
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun retry() {
        refreshCountry(_countryCode.value, force = true)
    }

    fun markChannelPlayed(channel: TvChannel) {
        viewModelScope.launch {
            preferences.saveLastPlayed("tv", channel.id, channel.countryCode)
        }
    }

    private fun refreshCountry(code: String, force: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.channels.isEmpty(), errorArabic = null) }
            val result = repository.refreshCountry(code, force = force)
            result.onFailure {
                if (_countryCode.value == code && _uiState.value.channels.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorArabic = "تعذر تحميل قنوات هذا البلد حالياً، تأكد من الاتصال بالإنترنت وأعد المحاولة"
                        )
                    }
                }
            }.onSuccess { list ->
                if (_countryCode.value == code) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorArabic = if (list.isEmpty()) "لا توجد قنوات متاحة لهذا البلد حالياً" else null
                        )
                    }
                }
            }
        }
    }
}
