package com.masar.app.ui.radio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masar.app.data.local.UserPreferencesRepository
import com.masar.app.data.repository.RadioRepository
import com.masar.app.domain.model.Country
import com.masar.app.domain.model.FmPreset
import com.masar.app.domain.model.RadioStation
import com.masar.app.domain.model.SupportedCountries
import com.masar.app.player.AudioPlaybackController
import com.masar.app.radio.FmRadioHardwareController
import com.masar.app.radio.FmTunerState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RadioMode(val labelArabic: String) {
    INTERNET("راديو الإنترنت"),
    FM_TUNER("موالف الموجات")
}

data class RadioUiState(
    val mode: RadioMode = RadioMode.INTERNET,
    val selectedCountry: Country = SupportedCountries.SAUDI_ARABIA,
    val stations: List<RadioStation> = emptyList(),
    val fmPresets: List<FmPreset> = emptyList(),
    val isLoading: Boolean = true,
    val errorArabic: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class RadioViewModel(
    private val repository: RadioRepository,
    private val preferences: UserPreferencesRepository,
    private val audioController: AudioPlaybackController,
    val fmController: FmRadioHardwareController,
    initialCountryCode: String
) : ViewModel() {

    private val _countryCode = MutableStateFlow(SupportedCountries.fromCode(initialCountryCode).code)
    private val _uiState = MutableStateFlow(
        RadioUiState(
            selectedCountry = SupportedCountries.fromCode(initialCountryCode),
            fmPresets = fmController.presetsForCountry(initialCountryCode)
        )
    )
    val uiState: StateFlow<RadioUiState> = _uiState.asStateFlow()
    val fmState: StateFlow<FmTunerState> = fmController.state

    init {
        viewModelScope.launch {
            _countryCode.flatMapLatest { code ->
                repository.observeStations(code)
            }.collect { list ->
                _uiState.update {
                    it.copy(
                        stations = list,
                        isLoading = if (list.isNotEmpty()) false else it.isLoading,
                        errorArabic = if (list.isNotEmpty()) null else it.errorArabic
                    )
                }
            }
        }
        refreshCountry(_countryCode.value, force = false)
    }

    fun setMode(mode: RadioMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun selectCountry(country: Country) {
        if (_countryCode.value == country.code) return
        _countryCode.value = country.code
        _uiState.update {
            it.copy(
                selectedCountry = country,
                fmPresets = fmController.presetsForCountry(country.code),
                isLoading = true,
                errorArabic = null
            )
        }
        refreshCountry(country.code, force = false)
    }

    fun playStation(station: RadioStation) {
        audioController.playRadioStation(station)
        viewModelScope.launch {
            preferences.saveLastPlayed("radio", station.uuid, station.countryCode)
        }
    }

    fun playNextStation(currentUuid: String) {
        val list = _uiState.value.stations
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.uuid == currentUuid }
        val next = list[(idx + 1).mod(list.size)]
        playStation(next)
    }

    fun playPreviousStation(currentUuid: String) {
        val list = _uiState.value.stations
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.uuid == currentUuid }
        val prev = list[(idx - 1).mod(list.size)]
        playStation(prev)
    }

    fun tunePreset(preset: FmPreset) {
        fmController.tuneTo(preset.frequencyMhz)
        // Smart simulcast bridge when direct hardware chip isn't available
        val match = _uiState.value.stations.firstOrNull {
            it.nameArabic.contains(preset.fallbackSearchKeyword)
        }
        if (match != null) {
            playStation(match)
        }
    }

    fun retry() {
        refreshCountry(_countryCode.value, force = true)
    }

    private fun refreshCountry(code: String, force: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.stations.isEmpty(), errorArabic = null) }
            val result = repository.refreshCountry(code, force = force)
            result.onFailure {
                if (_countryCode.value == code && _uiState.value.stations.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorArabic = "تعذر تحميل الإذاعات حالياً، تأكد من الاتصال بالإنترنت"
                        )
                    }
                }
            }.onSuccess { list ->
                if (_countryCode.value == code) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorArabic = if (list.isEmpty()) "لا توجد إذاعات متاحة لهذا البلد حالياً" else null
                        )
                    }
                }
            }
        }
    }
}
