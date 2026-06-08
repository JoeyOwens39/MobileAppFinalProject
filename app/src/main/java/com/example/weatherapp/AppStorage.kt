package com.example.weatherapp

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map


private val Context.dataStore by preferencesDataStore("weather_prefs")

class AppStorage(private val context: Context) {

    private val gson = Gson()

    // Read all saved settings as one object
    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            askedAboutGps = prefs[KEY_ASKED_GPS] ?: false,
            useGps = prefs[KEY_USE_GPS] ?: false,
            defaultCity = readCity(prefs),
            favorites = readFavorites(prefs[KEY_FAVORITES]),
        )
    }

    suspend fun saveGpsChoice(useGps: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ASKED_GPS] = true
            prefs[KEY_USE_GPS] = useGps
        }
    }

    suspend fun saveDefaultCity(city: City) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CITY_NAME] = city.name
            prefs[KEY_CITY_LAT] = city.lat
            prefs[KEY_CITY_LON] = city.lon
            prefs[KEY_CITY_COUNTRY] = city.country
            if (city.state != null) prefs[KEY_CITY_STATE] = city.state else prefs.remove(KEY_CITY_STATE)
            prefs[KEY_USE_GPS] = false
        }
    }

    suspend fun addFavorite(city: City) {
        context.dataStore.edit { prefs ->
            val list = readFavorites(prefs[KEY_FAVORITES]).toMutableList()
            val alreadySaved = list.any { it.lat == city.lat && it.lon == city.lon }
            if (!alreadySaved) {
                list.add(city)
                prefs[KEY_FAVORITES] = gson.toJson(list)
            }
        }
    }

    suspend fun removeFavorite(city: City) {
        context.dataStore.edit { prefs ->
            val list = readFavorites(prefs[KEY_FAVORITES])
                .filterNot { it.lat == city.lat && it.lon == city.lon }
            prefs[KEY_FAVORITES] = gson.toJson(list)
        }
    }

    private fun readCity(prefs: androidx.datastore.preferences.core.Preferences): City? {
        val name = prefs[KEY_CITY_NAME] ?: return null
        val lat = prefs[KEY_CITY_LAT] ?: return null
        val lon = prefs[KEY_CITY_LON] ?: return null
        val country = prefs[KEY_CITY_COUNTRY] ?: return null
        return City(name, lat, lon, country, prefs[KEY_CITY_STATE])
    }

    private fun readFavorites(json: String?): List<City> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val type = object : TypeToken<List<City>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private val KEY_ASKED_GPS = booleanPreferencesKey("asked_gps")
        private val KEY_USE_GPS = booleanPreferencesKey("use_gps")
        private val KEY_CITY_NAME = stringPreferencesKey("city_name")
        private val KEY_CITY_LAT = doublePreferencesKey("city_lat")
        private val KEY_CITY_LON = doublePreferencesKey("city_lon")
        private val KEY_CITY_COUNTRY = stringPreferencesKey("city_country")
        private val KEY_CITY_STATE = stringPreferencesKey("city_state")
        private val KEY_FAVORITES = stringPreferencesKey("favorites")
    }
}

data class AppSettings(
    val askedAboutGps: Boolean,
    val useGps: Boolean,
    val defaultCity: City?,
    val favorites: List<City>,
)
