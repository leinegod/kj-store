package com.leinegod.kjstore.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
fun DiscoverScreen(
    uiState: StoreUiState,
    onRefresh: () -> Unit,
    onShareStore: () -> Unit,
    onSelectTag: (String?) -> Unit,
    onAppClick: (String) -> Unit,
    onDownloadOrUpdate: (AppEntry) -> Unit,
    onCancelDownload: (String) -> Unit,
    onOpenApp: (String) -> Unit,
    onStartStoreUpdate: () -> Unit,
    onCancelStoreUpdate: () -> Unit,
    onDismissStoreBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allTags = remember(uiState.appsWithStatus) {
        uiState.appsWithStatus
            .flatMap { it.app.tags }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }
    val filteredApps = remember(uiState.appsWithStatus, uiState.selectedTag) {
        val tag = uiState.selectedTag
        if (tag.isNullOrBlank()) {
            uiState.appsWithStatus
        } else {
            uiState.appsWithStatus.filter { it.app.tags.contains(tag) }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "KJ 商店",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "精选原创作品 · 安全下载与更新",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            actions = {
                IconButton(onClick = onShareStore) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "分享商店"
                    )
                }
                IconButton(onClick = onRefresh, enabled = !uiState.isLoading) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "刷新清单"
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        if (uiState.isLoading && uiState.appsWithStatus.isNotEmpty()) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        when {
            uiState.isLoading && uiState.appsWithStatus.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "正在加载作品列表…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            uiState.errorMessage != null && uiState.appsWithStatus.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "暂时无法连接商店",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onRefresh) {
                            Text("重新加载")
                        }
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.showStoreUpdateBanner && uiState.storeSelfUpdate != null) {
                        item(key = "store_update_banner") {
                            StoreSelfUpdateCard(
                                storeUpdate = uiState.storeSelfUpdate,
                                downloadState = uiState.storeDownloadState,
                                showDismissButton = true,
                                onUpdateClick = onStartStoreUpdate,
                                onCancelClick = onCancelStoreUpdate,
                                onDismissClick = onDismissStoreBanner
                            )
                        }
                    }

                    if (uiState.isOfflineCache) {
                        item(key = "offline_banner") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "离线模式：正在展示上次缓存的列表",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item(key = "summary_row") {
                        val total = uiState.appsWithStatus.size
                        val installedCount = uiState.appsWithStatus.count { it.installed != null }
                        val updatableCount = uiState.appsWithStatus.count {
                            it.status == InstallStatus.UPDATE_AVAILABLE
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StatPill(text = "共 $total 款作品")
                            StatPill(text = "已装 $installedCount 款")
                            if (updatableCount > 0) {
                                StatPill(
                                    text = "$updatableCount 款可更新",
                                    highlighted = true
                                )
                            }
                        }
                    }

                    if (allTags.size >= 2) {
                        item(key = "tag_filter_row") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    FilterChip(
                                        selected = uiState.selectedTag == null,
                                        onClick = { onSelectTag(null) },
                                        label = { Text("全部") }
                                    )
                                }
                                items(allTags, key = { it }) { tag ->
                                    FilterChip(
                                        selected = uiState.selectedTag == tag,
                                        onClick = { onSelectTag(tag) },
                                        label = { Text(tag) }
                                    )
                                }
                            }
                        }
                    }

                    items(
                        items = filteredApps,
                        key = { it.app.id }
                    ) { item ->
                        AppListCard(
                            item = item,
                            downloadState = uiState.downloads[item.app.id] ?: DownloadState.Idle,
                            onClick = { onAppClick(item.app.id) },
                            onInstallOrUpdate = { onDownloadOrUpdate(item.app) },
                            onCancelDownload = { onCancelDownload(item.app.id) },
                            onOpen = { onOpenApp(item.app.packageName) }
                        )
                    }

                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    text: String,
    highlighted: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
            color = if (highlighted) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun AppListCard(
    item: AppWithStatus,
    downloadState: DownloadState,
    onClick: () -> Unit,
    onInstallOrUpdate: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpen: () -> Unit
) {
    val app = item.app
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
                size = 58.dp,
                cornerRadius = 15.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (app.tagline.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = app.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                val metaText = buildMetaSummary(item)
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.status == InstallStatus.UPDATE_AVAILABLE) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            CompactAppActionButton(
                item = item,
                downloadState = downloadState,
                onInstallOrUpdate = onInstallOrUpdate,
                onCancelDownload = onCancelDownload,
                onOpen = onOpen
            )
        }
    }
}

private fun buildMetaSummary(item: AppWithStatus): String {
    val app = item.app
    val installed = item.installed
    val sizeLabel = if (app.sizeBytes > 0L) " · ${Formatters.formatFileSize(app.sizeBytes)}" else ""
    return when (item.status) {
        InstallStatus.UPDATE_AVAILABLE -> {
            "v${installed?.versionName} → v${app.versionName}$sizeLabel"
        }
        InstallStatus.UP_TO_DATE -> {
            "已装最新 v${installed?.versionName}$sizeLabel"
        }
        InstallStatus.NOT_INSTALLED -> {
            "v${app.versionName}$sizeLabel"
        }
        InstallStatus.PENDING_RELEASE -> {
            if (installed != null) {
                "本地 v${installed.versionName} · 敬请期待"
            } else {
                "v${app.versionName} · 敬请期待"
            }
        }
    }
}
