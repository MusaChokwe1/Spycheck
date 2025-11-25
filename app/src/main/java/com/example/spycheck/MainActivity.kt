package com.example.spycheck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.example.spycheck.ui.screens.AppDetailScreen
import com.example.spycheck.ui.screens.InstalledAppsScreen
import com.example.spycheck.ui.screens.ReportScreen
import com.example.spycheck.ui.screens.SummaryScreenDynamic
import com.example.spycheck.ui.theme.SpyCheckTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SpyCheckTheme {
                SpyCheckApp()
            }
        }
    }
}

@Composable
fun SpyCheckApp() {
    val navController = rememberNavController()

    val items = listOf(
        "apps" to Icons.Filled.Home,
        "report" to Icons.Filled.List,
        "summary" to Icons.Filled.Info
    )

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFFC8E6C9) // same as safe apps color
            ) {
                items.forEach { (screen, icon) ->
                    NavigationBarItem(
                        selected = navController.currentDestination?.route == screen,
                        onClick = {
                            navController.navigate(screen) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        label = { Text(screen.replaceFirstChar { it.uppercase() }) },
                        icon = { Icon(icon, contentDescription = screen) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            selectedTextColor = Color.Black,
                            unselectedIconColor = Color.DarkGray,
                            unselectedTextColor = Color.DarkGray
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "apps",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("apps") { InstalledAppsScreen(navController) }
            composable("report") { ReportScreen(navController) }
            composable("summary") { SummaryScreenDynamic(navController) }
            composable("appDetail/{packageName}") { backStackEntry ->
                val packageName = backStackEntry.arguments?.getString("packageName") ?: ""
                AppDetailScreen(packageName)
            }
        }
    }
}
