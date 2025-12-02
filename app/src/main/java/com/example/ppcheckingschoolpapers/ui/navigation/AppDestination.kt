package com.example.ppcheckingschoolpapers.ui.navigation

import androidx.annotation.StringRes
import com.example.ppcheckingschoolpapers.R

enum class AppDestination(
    val route: String,
    @StringRes val labelRes: Int
) {
    Setup("setup", R.string.nav_setup),
    Scan("scan", R.string.nav_scan),
    Report("report", R.string.nav_report)
}

