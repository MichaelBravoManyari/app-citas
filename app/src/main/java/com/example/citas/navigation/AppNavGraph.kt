package com.example.citas.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.citas.domain.model.SelectedLocation
import com.example.citas.presentation.createappointment.CreateAppointmentScreen
import com.example.citas.presentation.home.HomeScreen
import com.example.citas.presentation.selectlocation.SelectLocationScreen

// ─────────────────────────────────────────────────────────────────────────────
// Routes
// ─────────────────────────────────────────────────────────────────────────────

object AppRoutes {
    const val HOME = "home"
    const val CREATE_APPOINTMENT = "create_appointment"
    const val SELECT_LOCATION = "select_location"
}

const val SELECTED_LOCATION_NAV_KEY = "selectedLocation"

// ─────────────────────────────────────────────────────────────────────────────
// Root NavHost
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController(),
    startDestination: String = AppRoutes.HOME
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        homeScreen(navController)
        createAppointmentScreen(navController)
        selectLocationScreen(navController)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Home destination
// ─────────────────────────────────────────────────────────────────────────────

private fun NavGraphBuilder.homeScreen(navController: NavController) {
    composable(
        route = AppRoutes.HOME
    ) {
        HomeScreen(
            onNavigateToCreateAppointment = {
                navController.navigate(AppRoutes.CREATE_APPOINTMENT)
            }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// CreateAppointment destination
// ─────────────────────────────────────────────────────────────────────────────

private fun NavGraphBuilder.createAppointmentScreen(navController: NavController) {
    composable(
        route = AppRoutes.CREATE_APPOINTMENT
    ) { backStackEntry ->
        val selectedLocationString =
            backStackEntry.savedStateHandle.get<String>(SELECTED_LOCATION_NAV_KEY)
        val selectedLocation = if (selectedLocationString != null) SelectedLocation.fromNavString(
            selectedLocationString
        ) else null
        CreateAppointmentScreen(
            onNavigateBack = {
                navController.popBackStack()
            },
            onNavigateToSelectLocation = {
                navController.navigate(AppRoutes.SELECT_LOCATION)
            },
            selectedLocation = selectedLocation
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SelectLocation destination
// ─────────────────────────────────────────────────────────────────────────────

private fun NavGraphBuilder.selectLocationScreen(navController: NavController) {
    composable(
        route = AppRoutes.SELECT_LOCATION
    ) {
        SelectLocationScreen(
            onLocationConfirmed = { selectedLocation ->
                navController.previousBackStackEntry?.savedStateHandle?.set(
                    SELECTED_LOCATION_NAV_KEY,
                    selectedLocation.toNavString()
                )
                navController.popBackStack()
            },
            onNavigateBack = { navController.popBackStack() }
        )
    }
}
