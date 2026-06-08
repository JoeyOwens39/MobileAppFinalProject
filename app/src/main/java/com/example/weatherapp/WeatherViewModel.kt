package com.example.weatherapp

import android.annotation.SuppressLint
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val api = WeatherApi.service
    private val storage = AppStorage(application)
    private val locationClient = LocationServices.getFusedLocationProviderClient(application)

    val settings: StateFlow<AppSettings> = storage.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings(false, false, null, emptyList()))

    // Home screen
    val isLoading = MutableStateFlow(false)
    val errorMessage = MutableStateFlow<String?>(null)
    val weather = MutableStateFlow<WeatherInfo?>(null)
    val needsCitySearch = MutableStateFlow(false)

    // Search screen
    val searchText = MutableStateFlow("")
    val searchResults = MutableStateFlow<List<City>>(emptyList())
    val isSearching = MutableStateFlow(false)

    fun onGpsEnabled() {
        viewModelScope.launch {
            storage.saveGpsChoice(true)
            loadWeatherFromGps()
        }
    }

    fun onGpsDeclined() {
        viewModelScope.launch {
            storage.saveGpsChoice(false)
            needsCitySearch.value = true
            weather.value = null
            errorMessage.value = null
        }
    }

    fun loadWeatherOnStart() {
        val s = settings.value
        if (!s.askedAboutGps) return
        when {
            s.useGps -> loadWeatherFromGps()
            s.defaultCity != null -> loadWeatherForCity(s.defaultCity)
            else -> needsCitySearch.value = true
        }
    }

    fun refreshWeather() {
        val s = settings.value
        if (s.useGps) loadWeatherFromGps() else {
            val city = s.defaultCity
            if (city != null) loadWeatherForCity(city) else needsCitySearch.value = true
        }
    }

    @SuppressLint("MissingPermission")
    fun loadWeatherFromGps() {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            needsCitySearch.value = false
            try {
                val token = CancellationTokenSource()
                val location = locationClient.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    token.token,
                ).await() ?: throw Exception("Could not get location")
                val response = api.getWeather(location.latitude, location.longitude)
                weather.value = response.toWeatherInfo()
            } catch (e: Exception) {
                weather.value = null
                errorMessage.value = "Could not get weather from GPS. Try searching for a city."
            } finally {
                isLoading.value = false
            }
        }
    }

    fun loadWeatherForCity(city: City) {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            needsCitySearch.value = false
            try {
                val response = api.getWeather(city.lat, city.lon)
                weather.value = response.toWeatherInfo().copy(cityName = city.fullName())
            } catch (e: Exception) {
                weather.value = null
                errorMessage.value = "Could not load weather. Check your internet."
            } finally {
                isLoading.value = false
            }
        }
    }

    fun searchCities() {
        val query = searchText.value.trim()
        if (query.isEmpty()) {
            searchResults.value = emptyList()
            return
        }
        viewModelScope.launch {
            isSearching.value = true
            try {
                searchResults.value = api.searchCities(query)
            } catch (_: Exception) {
                searchResults.value = emptyList()
            } finally {
                isSearching.value = false
            }
        }
    }

    fun pickCityAsDefault(city: City) {
        viewModelScope.launch {
            storage.saveDefaultCity(city)
            loadWeatherForCity(city)
        }
    }

    fun toggleFavorite(city: City) {
        viewModelScope.launch {
            val favorites = settings.value.favorites
            if (favorites.any { it.lat == city.lat && it.lon == city.lon }) {
                storage.removeFavorite(city)
            } else {
                storage.addFavorite(city)
            }
        }
    }

    fun deleteFavorite(city: City) {
        viewModelScope.launch { storage.removeFavorite(city) }
    }

    fun pickFavoriteAsDefault(city: City) {
        viewModelScope.launch {
            storage.saveDefaultCity(city)
            loadWeatherForCity(city)
        }
    }
}
