package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.alerts.AlertNotificationHelper
import com.example.ui.LedgerViewModel
import com.example.ui.LedgerWatchScaffold
import com.example.ui.theme.LedgerWatchTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val appContainer = (application as LedgerWatchApp).container
        val openAlertsInitially = intent?.getBooleanExtra(AlertNotificationHelper.EXTRA_OPEN_ALERTS, false) == true

        setContent {
            LedgerWatchTheme {
                val vm: LedgerViewModel = viewModel(
                    factory = LedgerViewModel.Factory(
                        repository = appContainer.repository,
                        stockRepository = appContainer.stockRepository,
                        newsRepository = appContainer.newsRepository,
                        initialOpenAlerts = openAlertsInitially
                    )
                )
                val state by vm.uiState.collectAsStateWithLifecycle()

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    vm.onNotificationPermissionResult(granted)
                }

                // Prompt once on Android 13+ if user hasn't granted notifications yet
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !appContainer.notificationHelper.hasNotificationPermission()
                    ) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                LedgerWatchScaffold(
                    state = state,
                    viewModel = vm,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            vm.onNotificationPermissionResult(true)
                        }
                    }
                )
            }
        }
    }
}
