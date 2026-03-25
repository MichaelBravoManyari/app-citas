package com.example.citas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.citas.navigation.AppNavGraph
import com.example.citas.presentation.theme.AppointmentsTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single-Activity entry point for the Citas app.
 *
 * - [enableEdgeToEdge] makes the app draw behind system bars so the map
 *   extends to true full-screen (status bar + navigation bar).
 * - [AppointmentsTheme] controls colors and typography app-wide.
 * - [com.example.citas.navigation.AppNavGraph] owns all screen destinations and back-stack.
 * - @[AndroidEntryPoint] enables Hilt injection into this Activity.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Draw content behind the status and navigation bars.
        enableEdgeToEdge()

        setContent {
            AppointmentsTheme {
                AppNavGraph()
            }
        }
    }
}
