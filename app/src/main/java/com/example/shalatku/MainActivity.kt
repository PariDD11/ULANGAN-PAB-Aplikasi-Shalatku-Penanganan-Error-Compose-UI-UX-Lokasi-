package com.example.shalatku

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.filled.Menu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.shalatku.data.DatabaseProvider
import com.example.shalatku.data.LocationProvider
import com.example.shalatku.data.ShalatkuSettingsRepository
import com.example.shalatku.ui.theme.ShalatkuTheme

/**
 * @author      masjohncook
 * @status      Development
 *
 * Single Activity, Compose-only. Hosts one NavHost with five top-level destinations
 * (Home, Tracker, Tasbih, Qibla, Log) reachable from the bottom NavigationBar, plus two
 * secondary destinations reachable by tapping into something (PrayerDetail from
 * Tracker, Settings from Home's hamburger menu) where the bottom bar is hidden.
 */

// Material "expanded" width breakpoint: at this width or more, Home shows two panes.
private const val EXPANDED_WIDTH_DP = 840

/** Single Activity entry point; just hosts the Compose UI inside [ShalatkuTheme]. */
class MainActivity : ComponentActivity() {
    /** Enables edge-to-edge display and sets the Compose content for this Activity. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShalatkuTheme {
                ShalatkuApp()
            }
        }
    }
}

// Builds a ShalatkuViewModel wired to the real Room database + DataStore repository +
// location provider for this Context (real schedule/Qibla). The same
// ShalatkuSettingsRepository instance satisfies both the RoundSizeRepository and
// PrayerCalculationSettingsRepository interfaces -- see ShalatkuSettingsRepository.kt.
/**
 * Creates a [ViewModelProvider.Factory] that constructs [ShalatkuViewModel] with real
 * Room/DataStore/location dependencies bound to [context].
 * @param context the Context used to obtain the database, settings, and location provider.
 * @return a factory suitable for `viewModel(factory = ...)`.
 */
private fun shalatkuViewModelFactory(context: android.content.Context): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val dao = DatabaseProvider.getDatabase(context).prayerLogDao()
            val settingsRepository = ShalatkuSettingsRepository(context)
            val locationProvider = LocationProvider(context)
            return ShalatkuViewModel(dao, settingsRepository, settingsRepository, locationProvider) as T
        }
    }

// Only this composable knows the ViewModel. Screens get values and lambdas.
/**
 * Root composable for the app: owns the [ShalatkuViewModel], the [NavController],
 * and the location-permission request, then renders the Scaffold with its top bar,
 * bottom navigation, and the per-destination NavHost content.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShalatkuApp() {
    val context = LocalContext.current
    val viewModel: ShalatkuViewModel = viewModel(factory = shalatkuViewModelFactory(context))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val expanded = LocalConfiguration.current.screenWidthDp >= EXPANDED_WIDTH_DP

    // Ask for coarse location once, so the real prayer schedule + Qibla direction can
    // use it. If denied, PrayerRepository/LocationProvider fall back to a fixed city.
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val loadAll = {
        viewModel.onEvent(ShalatkuEvent.DataLoadRequested)
        viewModel.onEvent(ShalatkuEvent.QiblaLoadRequested)
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        locationGranted = granted
        // The first load ran before the user answered and used the default city.
        if (granted) loadAll()
    }
    LaunchedEffect(Unit) {
        if (!locationGranted) {
            permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        loadAll()
    }

    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    // Bottom bar only shows on the five top-level tabs, not on secondary destinations
    // reached by tapping into something (a prayer row, the hamburger menu).
    val showBottomBar = destination?.hasRoute<PrayerDetail>() != true &&
        destination?.hasRoute<Settings>() != true

    Scaffold(
        topBar = {
            // Hamburger menu lives only on Home, per the Settings screen's own note:
            // it is reached via this menu, not the bottom NavigationBar.
            if (destination?.hasRoute<Home>() == true || destination == null) {
                TopAppBar(
                    title = { Text("Shalatku") },
                    navigationIcon = {
                        IconButton(onClick = { navController.navigate(Settings) }) {
                            Icon(Icons.Default.Menu, contentDescription = "Settings menu")
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = destination?.hasRoute<Home>() == true,
                        onClick = { navController.navigateToTopLevel(Home) },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<Tracker>() == true,
                        onClick = { navController.navigateToTopLevel(Tracker) },
                        icon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                        label = { Text("Tracker") }
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<Tasbih>() == true,
                        onClick = { navController.navigateToTopLevel(Tasbih) },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        label = { Text("Tasbih") }
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<Qibla>() == true,
                        onClick = { navController.navigateToTopLevel(Qibla) },
                        icon = { Icon(Icons.Default.Explore, contentDescription = null) },
                        label = { Text("Qibla") }
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<Log>() == true,
                        onClick = { navController.navigateToTopLevel(Log) },
                        icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                        label = { Text("Log") }
                    )
                }
            }
        }
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        NavHost(navController = navController, startDestination = Home, modifier = contentModifier) {
            composable<Home> {
                HomeScreen(
                    prayers = uiState.prayers,
                    selectedDay = uiState.selectedDay,
                    onSelectDay = { viewModel.onEvent(ShalatkuEvent.DaySelected(it)) },
                    isLoading = uiState.isLoading,
                    errorMessage = uiState.errorMessage,
                    reminder = uiState.reminder,
                    locationName = uiState.locationName,
                    locationCoords = uiState.locationCoords,
                    isUpdatingLocation = uiState.isUpdatingLocation,
                    onRefreshLocation = { viewModel.onEvent(ShalatkuEvent.RefreshLocationRequested) },
                    onRetry = loadAll,
                    expanded = expanded
                )
            }
            composable<Tracker> {
                TrackerScreen(
                    prayers = uiState.prayers,
                    donePrayers = uiState.donePrayers,
                    doneCount = uiState.doneCount,
                    onToggle = { viewModel.onEvent(ShalatkuEvent.PrayerToggled(it)) },
                    onClear = { viewModel.onEvent(ShalatkuEvent.PrayersCleared) },
                    onPrayerClick = { name -> navController.navigate(PrayerDetail(name)) },
                    errorMessage = uiState.errorMessage
                )
            }
            composable<Tasbih> {
                TasbihScreen(
                    count = uiState.tasbihCount,
                    rounds = uiState.completedRounds,
                    roundSize = uiState.roundSize,
                    onIncrement = { viewModel.onEvent(ShalatkuEvent.TasbihIncremented) },
                    onReset = { viewModel.onEvent(ShalatkuEvent.TasbihReset) },
                    onSelectRoundSize = { viewModel.onEvent(ShalatkuEvent.RoundSizeSelected(it)) }
                )
            }
            composable<Qibla> {
                QiblaScreen(
                    direction = uiState.qiblaDirection,
                    errorMessage = uiState.errorMessage,
                    onRetry = loadAll
                )
            }
            composable<Log> {
                LogScreen(cells = uiState.weekLog)
            }
            composable<Settings> {
                SettingsScreen(
                    madhab = uiState.madhab,
                    calculationMethod = uiState.calculationMethod,
                    adzanNotificationsEnabled = uiState.adzanNotificationsEnabled,
                    onMadhabSelected = { viewModel.onEvent(ShalatkuEvent.MadhabSelected(it)) },
                    onCalculationMethodSelected = { viewModel.onEvent(ShalatkuEvent.CalculationMethodSelected(it)) },
                    onAdzanNotificationsToggled = { viewModel.onEvent(ShalatkuEvent.AdzanNotificationsToggled(it)) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable<PrayerDetail> { backStackEntry ->
                val route = backStackEntry.toRoute<PrayerDetail>()
                PrayerDetailScreen(
                    prayer = getPrayerByName(uiState.prayers, route.name),
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

// Clears the back stack up to Home, avoids duplicate destinations when tapping an
// already-active tab, and preserves each tab's own state (e.g. scroll position).
/**
 * Navigates to a top-level bottom-nav destination with standard single-top,
 * state-saving semantics so switching tabs feels instant and preserves scroll state.
 * @param route the top-level destination to navigate to.
 */
private fun NavController.navigateToTopLevel(route: Any) {
    navigate(route) {
        popUpTo(Home) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
