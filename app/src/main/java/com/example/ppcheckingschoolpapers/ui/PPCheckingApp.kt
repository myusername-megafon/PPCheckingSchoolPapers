package com.example.ppcheckingschoolpapers.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ppcheckingschoolpapers.ui.navigation.AppDestination
import com.example.ppcheckingschoolpapers.ui.report.ReportRoute
import com.example.ppcheckingschoolpapers.ui.scan.ScanRoute
import com.example.ppcheckingschoolpapers.ui.setup.TestSetupRoute

@Composable
fun PPCheckingApp() {
    val navController = rememberNavController()
    val destinations = listOf(
        AppDestination.Setup,
        AppDestination.Scan,
        AppDestination.Report
    )
    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                destinations.forEach { destination ->
                    NavigationBarItem(
                        selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        label = { Text(text = stringResource(id = destination.labelRes)) },
                        icon = {
                            val icon = when (destination) {
                                AppDestination.Setup -> Icons.Outlined.Edit
                                AppDestination.Scan -> Icons.Outlined.CameraAlt
                                AppDestination.Report -> Icons.Outlined.Assessment
                            }
                            Icon(imageVector = icon, contentDescription = null)
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Surface(modifier = Modifier.padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = AppDestination.Setup.route
            ) {
                composable(AppDestination.Setup.route) {
                    TestSetupRoute()
                }
                composable(AppDestination.Scan.route) {
                    ScanRoute()
                }
                composable(AppDestination.Report.route) {
                    ReportRoute()
                }
            }
        }
    }
}

