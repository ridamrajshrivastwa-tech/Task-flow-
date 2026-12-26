package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.weather.WeatherRepository
import com.example.data.weather.WeatherSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val snapshot: WeatherSnapshot) : WeatherUiState
    data class Error(val message: String, val cityName: String) : WeatherUiState
}

class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WeatherRepository(application.applicationContext)

    private val _state = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val state: StateFlow<WeatherUiState> = _state.asStateFlow()

    private var currentCity: String = "Mumbai"

    fun loadCity(cityName: String, forceRefresh: Boolean = false) {
        if (!forceRefresh && cityName == currentCity && _state.value is WeatherUiState.Success) {
            return
        }
        currentCity = cityName
        _state.value = WeatherUiState.Loading
        viewModelScope.launch {
            repository.fetchWeather(cityName)
                .onSuccess { snapshot ->
                    if (cityName == currentCity) {
                        _state.value = WeatherUiState.Success(snapshot)
                    }
                }
                .onFailure { err ->
                    if (cityName == currentCity) {
                        _state.value = WeatherUiState.Error(
                            message = err.message ?: "Could not load weather.",
                            cityName = cityName
                        )
                    }
                }
        }
    }

    fun loadByCoords(lat: Double, lon: Double, cityLabel: String, stateLabel: String = "Current Location") {
        currentCity = cityLabel
        _state.value = WeatherUiState.Loading
        viewModelScope.launch {
            repository.fetchWeatherByCoords(lat, lon, cityLabel, stateLabel)
                .onSuccess { snapshot ->
                    _state.value = WeatherUiState.Success(snapshot)
                }
                .onFailure { err ->
                    _state.value = WeatherUiState.Error(
                        message = err.message ?: "Could not load location weather.",
                        cityName = cityLabel
                    )
                }
        }
    }
}
