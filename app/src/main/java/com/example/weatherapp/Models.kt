package com.example.weatherapp


data class WeatherResponse(
    val name: String,
    val main: MainWeather,
    val weather: List<WeatherDescription>,
    val wind: Wind?,
)

data class MainWeather(val temp: Double, val humidity: Int)
data class WeatherDescription(val description: String)
data class Wind(val speed: Double)

// search results
data class City(
    val name: String,
    val lat: Double,
    val lon: Double,
    val country: String,
    val state: String? = null,
) {
    fun fullName(): String {
        return if (!state.isNullOrBlank()) "$name, $state, $country" else "$name, $country"
    }
}

// What to show on the home weather screen
data class WeatherInfo(
    val cityName: String,
    val tempC: Int,
    val description: String,
    val humidity: Int,
    val windSpeed: Double,
)

fun WeatherResponse.toWeatherInfo(): WeatherInfo {
    val desc = weather.firstOrNull()?.description?.replaceFirstChar { it.uppercase() } ?: ""
    return WeatherInfo(
        cityName = name,
        tempC = main.temp.toInt(),
        description = desc,
        humidity = main.humidity,
        windSpeed = wind?.speed ?: 0.0,
    )
}
