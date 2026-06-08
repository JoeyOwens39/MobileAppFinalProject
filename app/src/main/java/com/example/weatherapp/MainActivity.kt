package com.example.weatherapp

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.weatherapp.ui.screens.FavoritesScreen
import com.example.weatherapp.ui.screens.GpsPromptDialog
import com.example.weatherapp.ui.screens.SearchScreen
import com.example.weatherapp.ui.screens.WeatherScreen
import com.example.weatherapp.ui.theme.WeatherAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WeatherAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    WeatherApp()
                }
            }
        }
    }
}

private const val SCREEN_HOME = "home"
private const val SCREEN_SEARCH = "search"
private const val SCREEN_FAVORITES = "favorites"

@Composable
fun WeatherApp(viewModel: WeatherViewModel = viewModel()) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()

    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val weather by viewModel.weather.collectAsState()
    val needsCitySearch by viewModel.needsCitySearch.collectAsState()

    // After user answers the GPS question, load weather once
    LaunchedEffect(settings.askedAboutGps) {
        if (settings.askedAboutGps) viewModel.loadWeatherOnStart()
    }

    // Ask about GPS the first time only
    if (!settings.askedAboutGps) {
        val permissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { results ->
            val granted = results.values.any { it }
            if (granted) viewModel.onGpsEnabled() else viewModel.onGpsDeclined()
        }

        GpsPromptDialog(
            onEnableGps = {
                if (hasLocationPermission(context)) {
                    viewModel.onGpsEnabled()
                } else {
                    permissionLauncher.launch(locationPermissions)
                }
            },
            onDeclineGps = { viewModel.onGpsDeclined() },
        )
    }

    NavHost(navController = nav, startDestination = SCREEN_HOME) {
        composable(SCREEN_HOME) {
            WeatherScreen(
                isLoading = isLoading,
                errorMessage = errorMessage,
                weather = weather,
                needsCitySearch = needsCitySearch,
                useGps = settings.useGps,
                onRefresh = { viewModel.refreshWeather() },
                onSearch = { nav.navigate(SCREEN_SEARCH) },
                onFavorites = { nav.navigate(SCREEN_FAVORITES) },
            )
        }
        composable(SCREEN_SEARCH) {
            SearchScreen(
                viewModel = viewModel,
                onBack = { nav.popBackStack() },
                onCityPicked = { nav.popBackStack(SCREEN_HOME, false) },
            )
        }
        composable(SCREEN_FAVORITES) {
            FavoritesScreen(
                favorites = settings.favorites,
                onBack = { nav.popBackStack() },
                onDelete = { viewModel.deleteFavorite(it) },
                onPick = {
                    viewModel.pickFavoriteAsDefault(it)
                    nav.popBackStack(SCREEN_HOME, false)
                },
            )
        }
    }
}

private val locationPermissions = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

private fun hasLocationPermission(context: android.content.Context): Boolean {
    return locationPermissions.any { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PermissionChecker.PERMISSION_GRANTED
    }
}
