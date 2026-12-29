package com.leinegod.kjstore.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leinegod.kjstore.data.model.AppEntry
import com.leinegod.kjstore.data.model.AppWithStatus
import com.leinegod.kjstore.data.model.DownloadState
import com.leinegod.kjstore.data.model.InstallStatus
import com.leinegod.kjstore.ui.StoreUiState
import com.leinegod.kjstore.ui.components.CompactAppActionButton
import com.leinegod.kjstore.ui.components.Formatters
import com.leinegod.kjstore.ui.components.RemoteAppIcon
import com.leinegod.kjstore.ui.components.StoreSelfUpdateCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreen(
    uiState: StoreUiState,
    onRefresh: () -> Unit,
    onAppClick: (String) -> Unit,
    onDownloadOrUpdate: (AppEntry) -> Unit,
    onCancelDownload: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    onStartStoreUpdate: () -> Unit,
    onCancelStoreUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val updatableApps = uiState.appsWithStatus.filter { it.status == InstallStatus.UPDATE_AVAILABLE }
    val otherInstalledApps = uiState.appsWithStatus.filter {
        it.installed != null && it.status != InstallStatus.UPDATE_AVAILABLE
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = "更新管理",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            actions = {
                IconButton(onClick = onRefresh, enabled = !uiState.isLoading) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "检查更新"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.hasStoreUpdate && uiState.storeSelfUpdate != null) {
                item(key = "section_store_self") {
                    SectionTitle("商店自身更新")
                }
                item(key = "store_self_card") {
                    StoreSelfUpdateCard(
                        storeUpdate = uiState.storeSelfUpdate,
                        downloadState = uiState.storeDownloadState,
                        showDismissButton = false,
                        onUpdateClick = onStartStoreUpdate,
                        onCancelClick = onCancelStoreUpdate,
                        onDismissClick = {}
                    )
                }
            }

            if (updatableApps.isNotEmpty()) {
                item(key = "section_updatable") {
                    SectionTitle("可更新作品（${updatableApps.size}）")
                }
                items(updatableApps, key = { "upd_${it.app.id}" }) { item ->
                    UpdatableAppCard(
                        item = item,
                        downloadState = uiState.downloads[item.app.id] ?: DownloadState.Idle,
                        onClick = { onAppClick(item.app.id) },
                        onUpdate = { onDownloadOrUpdate(item.app) },
                        onCancel = { onCancelDownload(item.app.id) },
                        onOpenCurrent = { onOpenApp(item.app.packageName) }
                    )
                }
            } else if (!uiState.hasStoreUpdate) {
                item(key = "all_up_to_date") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "当前全部为最新版本",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "新版本推送到商店后不会自动安装，会在此处提醒你自主选择。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            if (otherInstalledApps.isNotEmpty()) {
                item(key = "section_installed") {
                    Spacer(Modifier.height(4.dp))
                    SectionTitle("已安装作品（${otherInstalledApps.size}）")
                }
                items(otherInstalledApps, key = { "inst_${it.app.id}" }) { item ->
                    InstalledSimpleCard(
                        item = item,
                        downloadState = uiState.downloads[item.app.id] ?: DownloadState.Idle,
                        onClick = { onAppClick(item.app.id) },
                        onOpen = { onOpenApp(item.app.packageName) },
                        onInstallOrUpdate = { onDownloadOrUpdate(item.app) },
                        onCancel = { onCancelDownload(item.app.id) }
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
private fun UpdatableAppCard(
    item: AppWithStatus,
    downloadState: DownloadState,
    onClick: () -> Unit,
    onUpdate: () -> Unit,
    onCancel: () -> Unit,
    onOpenCurrent: () -> Unit
) {
    val app = item.app
    val installed = item.installed
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RemoteAppIcon(
                    name = app.name,
                    iconUrl = app.iconUrl,
                    accentHex = app.accentColor,
                    size = 52.dp,
                    cornerRadius = 14.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "已装 v${installed?.versionName} → 最新 v${app.versionName} · ${Formatters.formatFileSize(app.sizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(8.dp))
                CompactAppActionButton(
                    item = item,
                    downloadState = downloadState,
                    onInstallOrUpdate = onUpdate,
                    onCancelDownload = onCancel,
                    onOpen = onOpenCurrent
                )
            }
            if (app.releaseNotes.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = app.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onOpenCurrent) {
                    Text("暂不更新，打开当前版")
                }
            }
        }
    }
}

@Composable
private fun InstalledSimpleCard(
    item: AppWithStatus,
    downloadState: DownloadState,
    onClick: () -> Unit,
    onOpen: () -> Unit,
    onInstallOrUpdate: () -> Unit,
    onCancel: () -> Unit
) {
    val app = item.app
    val installed = item.installed
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RemoteAppIcon(
                name = app.name,
                iconUrl = app.iconUrl,
                accentHex = app.accentColor,
                size = 48.dp,
                cornerRadius = 12.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append("已安装 ${Formatters.formatVersionLabel(installed?.versionName.orEmpty(), installed?.versionCode ?: 0L)}")
                        if (item.status == InstallStatus.PENDING_RELEASE) {
                            append(" · 商店待上架 APK")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            CompactAppActionButton(
                item = item,
                downloadState = downloadState,
                onInstallOrUpdate = onInstallOrUpdate,
                onCancelDownload = onCancel,
                onOpen = onOpen
            )
        }
    }
}
