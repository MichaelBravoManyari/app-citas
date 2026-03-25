package com.example.citas.presentation.theme

import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────────────────
// Brand palette extracted from the design reference screenshot:
//   • Dark navy  #0A1628  — primary action (Confirm button)
//   • Azure blue #1565C0  — map marker, primary container tints
//   • Teal green #4CAF50  — confirmation check badge
//   • Neutral surfaces    — white card, light grey chips
// ─────────────────────────────────────────────────────────────────────────────

// Primary — dark navy
val NavyDark        = Color(0xFF0A1628)
val NavyMedium      = Color(0xFF1A2E4A)
val NavyLight       = Color(0xFF2E4A6E)

// Secondary — azure / maps blue
val AzurePrimary    = Color(0xFF1565C0)
val AzureContainer  = Color(0xFFD6E4FF)
val OnAzureContainer = Color(0xFF001B50)

// Tertiary — success green (check badge)
val SuccessGreen    = Color(0xFF4CAF50)
val SuccessGreenDark = Color(0xFF388E3C)

// Neutrals
val SurfaceWhite    = Color(0xFFFFFFFF)
val SurfaceVariant  = Color(0xFFF3F4F6)
val OutlineVariant  = Color(0xFFE0E0E0)
val OnSurfaceDark   = Color(0xFF111827)
val OnSurfaceMedium = Color(0xFF6B7280)

// Error
val ErrorRed        = Color(0xFFD32F2F)
val ErrorContainer  = Color(0xFFFFDAD6)
val OnErrorContainer = Color(0xFF410002)

// Dark theme counterparts
val NavyDarkDark        = Color(0xFFADC8FF)
val NavyMediumDark      = Color(0xFF6B8EB5)
val SurfaceDark         = Color(0xFF1A1C1E)
val SurfaceVariantDark  = Color(0xFF2C2D30)
val OutlineVariantDark  = Color(0xFF44474E)
val OnSurfaceDarkDark   = Color(0xFFE2E2E6)
val OnSurfaceMediumDark = Color(0xFFC4C7CF)