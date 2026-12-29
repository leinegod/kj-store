package com.leinegod.kjstore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leinegod.kjstore.data.model.DownloadState
import com.leinegod.kjstore.data.settings.StoreSettings
import com.leinegod.kjstore.ui.StoreTab
import com.leinegod.kjstore.ui.StoreViewModel
import com.leinegod.kjstore.ui.screens.AppDetailScreen
import com.leinegod.kjstore.ui.screens.DiscoverScreen
import com.leinegod.kjstore.ui.screens.SettingsScreen
import com.leinegod.kjstore.ui.screens.UpdatesScreen
import com.leinegod.kjstore.ui.theme.KJStoreTheme

class MainActivity : ComponentActivity() {
    private val viewModel: StoreViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            KJStoreTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(uiState.snackbarMessage) {
                    val message = uiState.snackbarMessage
                    if (message != null) {
                        snackbarHostState.showSnackbar(message)
                        viewModel.consumeSnackbar()
                    }
                }

                val selectedApp = uiState.selectedApp
                BackHandler(enabled = selectedApp != null) {
                    viewModel.closeAppDetail()
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (selectedApp == null) {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = uiState.selectedTab == StoreTab.DISCOVER,
                                    onClick = { viewModel.selectTab(StoreTab.DISCOVER) },
                                    icon = { Icon(Icons.Rounded.Apps, contentDescription = null) },
                                    label = { Text("作品") }
                                )
                                NavigationBarItem(
                                    selected = uiState.selectedTab == StoreTab.UPDATES,
                                    onClick = { viewModel.selectTab(StoreTab.UPDATES) },
                                    icon = {
                                        val count = uiState.updatableCount
                                        BadgedBox(
                                            badge = {
                                                if (count > 0) {
                                                    Badge { Text(count.toString()) }
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null)
                                        }
                                    },
                                    label = { Text("更新") }
                                )
                                NavigationBarItem(
                                    selected = uiState.selectedTab == StoreTab.SETTINGS,
                                    onClick = { viewModel.selectTab(StoreTab.SETTINGS) },
                                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                    label = { Text("设置") }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    if (selectedApp != null) {
                        AppDetailScreen(
                            item = selectedApp,
                            downloadState = uiState.downloads[selectedApp.app.id]
                                ?: DownloadState.Idle,
                            onBack = viewModel::closeAppDetail,
                            onDownloadOrUpdate = { viewModel.startAppDownload(selectedApp.app) },
                            onCancelDownload = { viewModel.cancelDownload(selectedApp.app.id) },
                            onOpenApp = { viewModel.launchInstalledApp(selectedApp.app.packageName) },
                            onUninstallApp = { viewModel.uninstallInstalledApp(selectedApp.app.packageName) },
                            onOpenSourceUrl = viewModel::openExternalUrl,
                            modifier = Modifier.padding(innerPadding)
                        )
                    } else {
                        when (uiState.selectedTab) {
                            StoreTab.DISCOVER -> DiscoverScreen(
                                uiState = uiState,
                                onRefresh = { viewModel.refreshCatalog(showFeedbackOnSuccess = true) },
                                onShareStore = viewModel::shareStore,
                                onSelectTag = viewModel::selectTag,
                                onAppClick = viewModel::openAppDetail,
                                onDownloadOrUpdate = viewModel::startAppDownload,
                                onCancelDownload = viewModel::cancelDownload,
                                onOpenApp = viewModel::launchInstalledApp,
                                onStartStoreUpdate = viewModel::startStoreSelfUpdate,
                                onCancelStoreUpdate = {
                                    viewModel.cancelDownload(
                                        com.leinegod.kjstore.data.download.ApkDownloadManager.STORE_SELF_DOWNLOAD_KEY
                                    )
                                },
                                onDismissStoreBanner = viewModel::dismissStoreUpdateBanner,
                                modifier = Modifier.padding(innerPadding)
                            )
                            StoreTab.UPDATES -> UpdatesScreen(
                                uiState = uiState,
                                onRefresh = { viewModel.refreshCatalog(showFeedbackOnSuccess = true) },
                                onAppClick = viewModel::openAppDetail,
                                onDownloadOrUpdate = viewModel::startAppDownload,
                                onCancelDownload = viewModel::cancelDownload,
                                onOpenApp = viewModel::launchInstalledApp,
                                onStartStoreUpdate = viewModel::startStoreSelfUpdate,
                                onCancelStoreUpdate = {
                                    viewModel.cancelDownload(
                                        com.leinegod.kjstore.data.download.ApkDownloadManager.STORE_SELF_DOWNLOAD_KEY
                                    )
                                },
                                modifier = Modifier.padding(innerPadding)
                            )
                            StoreTab.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                onMirrorEnabledChange = viewModel::updateMirrorEnabled,
                                onSaveMirrorPrefix = viewModel::updateMirrorPrefix,
                                onSaveCatalogUrl = viewModel::updateCatalogUrl,
                                onResetDefaults = viewModel::resetSettingsDefaults,
                                onClearCache = viewModel::clearApkCache,
                                onCheckStoreUpdate = {
                                    viewModel.refreshCatalog(showFeedbackOnSuccess = true)
                                },
                                onStartStoreUpdate = viewModel::startStoreSelfUpdate,
                                onShareStore = viewModel::shareStore,
                                onOpenWebsite = {
                                    viewModel.openExternalUrl(StoreSettings.STORE_SHARE_URL)
                                },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                    }
                }

                if (uiState.showInstallPermissionDialog) {
                    AlertDialog(
                        onDismissRequest = viewModel::dismissInstallPermissionDialog,
                        title = { Text("需要安装权限") },
                        text = {
                            Text("请允许「KJ 商店」安装未知来源应用，授权返回后将自动继续唤起系统安装器。")
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    startActivity(viewModel.createUnknownSourcesIntent())
                                }
                            ) {
                                Text("去授权")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = viewModel::dismissInstallPermissionDialog) {
                                Text("取消")
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }
}
