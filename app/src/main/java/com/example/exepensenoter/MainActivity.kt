package com.example.exepensenoter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.*
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.exepensenoter.ui.DashboardScreen
import com.example.exepensenoter.ui.SettingsScreen
import com.example.exepensenoter.ui.ExpenseViewModel
import com.example.exepensenoter.ui.ExpenseViewModelFactory
import com.example.exepensenoter.ui.theme.ExepenseNoterTheme

enum class Screen {
    Dashboard, Settings
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            val viewModel: ExpenseViewModel = viewModel(
                factory = ExpenseViewModelFactory(application),
            )

            var currentScreen by remember { mutableStateOf(Screen.Dashboard) }

            val setStorageLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("text/csv"),
            ) { uri ->
                uri?.let {
                    contentResolver.takePersistableUriPermission(
                        it,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                    viewModel.setCustomStorage(it)
                }
            }

            val importLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                uri?.let {
                    contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    viewModel.importCSV(it)
                }
            }

            val exportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("text/csv"),
            ) { uri ->
                uri?.let {
                    contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    viewModel.exportCSV(it)
                }
            }

            ExepenseNoterTheme {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        val springSpec = spring<IntOffset>(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                        if (targetState == Screen.Settings) {
                            (slideInHorizontally(animationSpec = springSpec) { width -> width } + 
                             slideInVertically(animationSpec = springSpec) { height -> height / 20 } +
                             fadeIn()).togetherWith(
                                slideOutHorizontally(animationSpec = springSpec) { width -> -width } + 
                                fadeOut()
                            )
                        } else {
                            (slideInHorizontally(animationSpec = springSpec) { width -> -width } + 
                             slideInVertically(animationSpec = springSpec) { height -> height / 20 } +
                             fadeIn()).togetherWith(
                                slideOutHorizontally(animationSpec = springSpec) { width -> width } + 
                                fadeOut()
                            )
                        }
                    },
                    label = "screenTransition"
                ) { screen ->
                    when (screen) {
                        Screen.Dashboard -> {
                            DashboardScreen(
                                viewModel = viewModel,
                                onOpenSettings = { currentScreen = Screen.Settings }
                            )
                        }
                        Screen.Settings -> {
                            BackHandler {
                                currentScreen = Screen.Dashboard
                            }
                            SettingsScreen(
                                viewModel = viewModel,
                                onBack = { currentScreen = Screen.Dashboard },
                                onSetStorage = { setStorageLauncher.launch("expenses.csv") },
                                onImport = { importLauncher.launch(arrayOf("text/comma-separated-values", "text/csv")) },
                                onExport = { exportLauncher.launch("exported_expenses.csv") },
                                onClearData = { viewModel.clearAllData() }
                            )
                        }
                    }
                }
            }
        }
    }
}
