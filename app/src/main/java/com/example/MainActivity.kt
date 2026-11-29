package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.SettingsRemote
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.navigation.NavRoutes
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.DevicesScreen
import com.example.ui.screens.RemoteScreen
import com.example.ui.theme.TvRemoteTheme
import com.example.viewmodel.RemoteViewModel

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {

    private val viewModel: RemoteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(Unit) {
                viewModel.snackbarMessages.collect { message ->
                    snackbarHostState.showSnackbar(message)
                }
            }

            TvRemoteTheme(themePreference = uiState.preferences.themePreference) {
                TvRemoteAppShell(
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState
                )
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                if (viewModel.handleHardwareVolumeKey(isVolumeUp = true)) true
                else super.onKeyDown(keyCode, event)
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                if (viewModel.handleHardwareVolumeKey(isVolumeUp = false)) true
                else super.onKeyDown(keyCode, event)
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }
}

@Composable
private fun TvRemoteAppShell(
    viewModel: RemoteViewModel,
    snackbarHostState: SnackbarHostState
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val destinations = remember {
        listOf(
            NavDestinationItem(
                route = NavRoutes.ROUTE_REMOTE,
                labelRes = R.string.nav_remote,
                selectedIcon = Icons.Rounded.SettingsRemote,
                unselectedIcon = Icons.Outlined.SettingsRemote,
                testTag = "nav_tab_remote"
            ),
            NavDestinationItem(
                route = NavRoutes.ROUTE_APPS,
                labelRes = R.string.nav_apps,
                selectedIcon = Icons.Rounded.Apps,
                unselectedIcon = Icons.Outlined.Apps,
                testTag = "nav_tab_apps"
            ),
            NavDestinationItem(
                route = NavRoutes.ROUTE_DEVICES,
                labelRes = R.string.nav_devices,
                selectedIcon = Icons.Rounded.Devices,
                unselectedIcon = Icons.Outlined.Devices,
                testTag = "nav_tab_devices"
            )
        )
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        destinations.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.route
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        destinations.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.route
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = NavRoutes.ROUTE_REMOTE,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(NavRoutes.ROUTE_REMOTE) {
                        RemoteScreen(
                            uiState = uiState,
                            onSelectMode = viewModel::setControlMode,
                            onSendCommand = { cmd -> viewModel.sendCommand(cmd) },
                            onSendChannelDigits = viewModel::sendChannelDigits,
                            onSendText = viewModel::sendText,
                            onBackspace = viewModel::sendBackspace,
                            onVoiceSearch = viewModel::voiceSearch,
                            onScrollWheel = viewModel::sendScrollWheel,
                            onPointerDelta = viewModel::sendPointerDelta,
                            onPointerClick = viewModel::sendPointerClick,
                            onReconnect = viewModel::reconnectActiveDevice,
                            onScanWifi = viewModel::startWifiScan,
                            onConnectDiscoveredTv = viewModel::addDiscoveredTv,
                            onAddFavoriteChannel = viewModel::addFavoriteChannel,
                            onNavigateToDevices = { navigateTo(NavRoutes.ROUTE_DEVICES) }
                        )
                    }

                    composable(NavRoutes.ROUTE_APPS) {
                        AppsScreen(
                            uiState = uiState,
                            onLaunchApp = viewModel::launchApp,
                            onRefreshApps = { viewModel.refreshTvApps() },
                            onTuneChannel = viewModel::sendChannelDigits,
                            onAddFavoriteChannel = viewModel::addFavoriteChannel,
                            onDeleteFavoriteChannel = viewModel::deleteFavoriteChannel
                        )
                    }

                    composable(NavRoutes.ROUTE_DEVICES) {
                        DevicesScreen(
                            uiState = uiState,
                            onStartScan = viewModel::startWifiScan,
                            onAddDiscoveredTv = { discovered ->
                                viewModel.addDiscoveredTv(discovered)
                                navigateTo(NavRoutes.ROUTE_REMOTE)
                            },
                            onProbeIp = viewModel::probeIpAddress,
                            onAddManualTv = { name, ip, port, mac, brand, token, irFallback ->
                                viewModel.addManualTv(name, ip, port, mac, brand, token, irFallback)
                                navigateTo(NavRoutes.ROUTE_REMOTE)
                            },
                            onSelectDevice = { device ->
                                viewModel.selectDevice(device)
                                navigateTo(NavRoutes.ROUTE_REMOTE)
                            },
                            onWakeDevice = viewModel::wakeActiveTv,
                            onDeleteDevice = viewModel::deleteDevice,
                            onStartBluetoothScan = viewModel::startBluetoothScan,
                            onConnectBluetoothTv = { candidate ->
                                viewModel.connectBluetoothTv(candidate)
                                navigateTo(NavRoutes.ROUTE_REMOTE)
                            },
                            onRefreshBluetooth = viewModel::refreshBluetoothState,
                            onHapticsChange = viewModel::setHapticsEnabled,
                            onHardwareVolumeChange = viewModel::setHardwareVolumeKeysEnabled,
                            onSensitivityChange = viewModel::setTouchpadSensitivity,
                            onThemeChange = viewModel::setThemePreference,
                            onIrBrandChange = viewModel::setIrBrandProfile
                        )
                    }
                }
            }
        }
    }
}
