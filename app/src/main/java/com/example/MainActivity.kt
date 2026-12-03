package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.SecurityViewModel
import com.example.ui.screens.ApkInspectionDialog
import com.example.ui.screens.AppDetailBottomSheet
import com.example.ui.screens.AppInspectorScreen
import com.example.ui.screens.CleanRemediationSheet
import com.example.ui.screens.QuarantineScreen
import com.example.ui.screens.ScannerDashboardScreen
import com.example.ui.screens.SystemHistoryScreen
import com.example.ui.screens.openAppInfoSettings
import com.example.ui.theme.CyberBg
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberCardBg
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TheanShieldTheme
import kotlinx.coroutines.launch

enum class MainDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    SCANNER(
        labelRes = R.string.nav_scanner,
        selectedIcon = Icons.Filled.Security,
        unselectedIcon = Icons.Outlined.Security,
        testTag = "nav_scanner",
    ),
    APPS(
        labelRes = R.string.nav_apps,
        selectedIcon = Icons.Filled.Apps,
        unselectedIcon = Icons.Outlined.Apps,
        testTag = "nav_apps",
    ),
    QUARANTINE(
        labelRes = R.string.nav_quarantine,
        selectedIcon = Icons.Filled.Lock,
        unselectedIcon = Icons.Outlined.Lock,
        testTag = "nav_quarantine",
    ),
    HISTORY(
        labelRes = R.string.nav_system,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history",
    ),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TheanShieldTheme {
                TheanShieldApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TheanShieldApp(
    viewModel: SecurityViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentDestination by rememberSaveable { mutableStateOf(MainDestination.SCANNER) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val copiedLogMsg = stringResource(R.string.msg_log_copied)

    val fileScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { viewModel.inspectApkFile(it) }
    }

    val restoreDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) {
            viewModel.completeRestoreToUri(uri)
        } else {
            viewModel.cancelRestoreRequest()
        }
    }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    if (currentDestination != MainDestination.SCANNER) {
        BackHandler {
            currentDestination = MainDestination.SCANNER
        }
    }

    val copyToClipboard: (label: String, value: String, toastMessage: String) -> Unit =
        { label, value, toastMessage ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
            scope.launch {
                snackbarHostState.showSnackbar(toastMessage)
            }
        }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 640.dp
        val quarantineCount = uiState.quarantinedItems.size

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = CyberBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                            )
                            Text(
                                text = stringResource(R.string.app_subtitle_kh),
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberEmerald,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = CyberCardBg,
                        titleContentColor = TextPrimary,
                    ),
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = CyberCardBg,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        MainDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    DestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        contentDescription = label,
                                        quarantineCount = quarantineCount,
                                    )
                                },
                                label = { Text(text = label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyberEmerald,
                                    selectedTextColor = CyberEmerald,
                                    indicatorColor = CyberBlue.copy(alpha = 0.22f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = CyberCardBg,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        MainDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    DestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        contentDescription = label,
                                        quarantineCount = quarantineCount,
                                    )
                                },
                                label = { Text(text = label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyberEmerald,
                                    selectedTextColor = CyberEmerald,
                                    indicatorColor = CyberBlue.copy(alpha = 0.22f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                            )
                        }
                    }
                }

                when (currentDestination) {
                    MainDestination.SCANNER -> ScannerDashboardScreen(
                        uiState = uiState,
                        onRefreshStatus = { viewModel.refreshDeviceStatus() },
                        onStartScan = { viewModel.startSecurityScan() },
                        onOpenClean = { viewModel.openCleanSheet() },
                        onScanFile = { fileScanLauncher.launch(arrayOf("*/*")) },
                        onOpenQuarantine = { currentDestination = MainDestination.QUARANTINE },
                        onCopyLogs = {
                            copyToClipboard("ConsoleLog", viewModel.exportConsoleText(), copiedLogMsg)
                        },
                        onClearLogs = { viewModel.clearConsoleLogs() },
                        onSocialTap = { platform, handle ->
                            copyToClipboard(
                                platform,
                                handle,
                                context.getString(R.string.social_copied_msg, platform, handle),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )

                    MainDestination.APPS -> AppInspectorScreen(
                        uiState = uiState,
                        onSearchChange = viewModel::updateSearchQuery,
                        onFilterChange = viewModel::updateFilter,
                        onAppClick = viewModel::selectApp,
                        onStartScan = {
                            currentDestination = MainDestination.SCANNER
                            viewModel.startSecurityScan()
                        },
                        onInspectApkUri = viewModel::inspectApkFile,
                        modifier = Modifier.weight(1f),
                    )

                    MainDestination.QUARANTINE -> QuarantineScreen(
                        uiState = uiState,
                        onSelectItem = viewModel::selectQuarantineItem,
                        onRestoreItem = { item ->
                            viewModel.requestRestoreItem(item)
                            restoreDocumentLauncher.launch(item.displayName)
                        },
                        onDeleteItem = viewModel::deleteQuarantinedItem,
                        onScanFileClick = { fileScanLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.weight(1f),
                    )

                    MainDestination.HISTORY -> SystemHistoryScreen(
                        uiState = uiState,
                        onClearHistory = viewModel::clearScanHistory,
                        onSocialTap = { platform, handle ->
                            copyToClipboard(
                                platform,
                                handle,
                                context.getString(R.string.social_copied_msg, platform, handle),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    uiState.selectedApp?.let { app ->
        AppDetailBottomSheet(
            app = app,
            onQuarantineApp = { targetApp ->
                viewModel.quarantineInstalledApp(targetApp) { pkg ->
                    openAppInfoSettings(context, pkg)
                }
            },
            onDismiss = { viewModel.selectApp(null) },
        )
    }

    if (uiState.showCleanSheet) {
        CleanRemediationSheet(
            uiState = uiState,
            onQuarantineApp = { targetApp ->
                viewModel.quarantineInstalledApp(targetApp) { pkg ->
                    openAppInfoSettings(context, pkg)
                }
            },
            onVerifyClean = { viewModel.verifyCleanRemediation() },
            onDismiss = { viewModel.dismissCleanSheet() },
        )
    }

    uiState.apkInspection?.let { result ->
        ApkInspectionDialog(
            result = result,
            onQuarantineFile = { inspected ->
                viewModel.quarantineInspectedFile(inspected)
            },
            onDismiss = { viewModel.dismissApkInspection() },
        )
    }
}

@Composable
private fun DestinationIcon(
    dest: MainDestination,
    selected: Boolean,
    contentDescription: String,
    quarantineCount: Int,
) {
    val iconVector = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest == MainDestination.QUARANTINE && quarantineCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = CyberGold,
                    contentColor = Color(0xFF211800),
                ) {
                    Text(text = quarantineCount.toString())
                }
            },
        ) {
            Icon(imageVector = iconVector, contentDescription = contentDescription)
        }
    } else {
        Icon(imageVector = iconVector, contentDescription = contentDescription)
    }
}
