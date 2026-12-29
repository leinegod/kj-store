package com.leinegod.kjstore.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leinegod.kjstore.BuildConfig
import com.leinegod.kjstore.data.model.AppWithStatus
import com.leinegod.kjstore.data.model.DownloadState
import com.leinegod.kjstore.data.model.InstallStatus
import com.leinegod.kjstore.data.model.StoreSelfUpdate

@Composable
fun CompactAppActionButton(
    item: AppWithStatus,
    downloadState: DownloadState,
    onInstallOrUpdate: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (downloadState) {
        is DownloadState.Downloading -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = modifier
            ) {
                val pct = downloadState.progress?.let { (it * 100).toInt() }
                FilledTonalButton(
                    onClick = onCancelDownload,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    if (downloadState.progress != null) {
                        CircularProgressIndicator(
                            progress = { downloadState.progress ?: 0f },
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        CircularProgressIndicator(
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (pct != null) "$pct%" else "下载中",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "取消下载",
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
        is DownloadState.Verifying -> {
            FilledTonalButton(
                onClick = {},
                enabled = false,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = modifier.height(36.dp)
            ) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("校验中", style = MaterialTheme.typography.labelLarge)
            }
        }
        is DownloadState.ReadyToInstall -> {
            Button(
                onClick = onInstallOrUpdate,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = modifier.height(36.dp)
            ) {
                Text("安装", style = MaterialTheme.typography.labelLarge)
            }
        }
        else -> {
            when (item.status) {
                InstallStatus.UPDATE_AVAILABLE -> {
                    Button(
                        onClick = onInstallOrUpdate,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                        modifier = modifier.height(36.dp)
                    ) {
                        Text("更新", style = MaterialTheme.typography.labelLarge)
                    }
                }
                InstallStatus.NOT_INSTALLED -> {
                    FilledTonalButton(
                        onClick = onInstallOrUpdate,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                        modifier = modifier.height(36.dp)
                    ) {
                        Text("获取", style = MaterialTheme.typography.labelLarge)
                    }
                }
                InstallStatus.UP_TO_DATE -> {
                    OutlinedButton(
                        onClick = onOpen,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                        modifier = modifier.height(36.dp)
                    ) {
                        Text("打开", style = MaterialTheme.typography.labelLarge)
                    }
                }
                InstallStatus.PENDING_RELEASE -> {
                    if (item.installed != null) {
                        OutlinedButton(
                            onClick = onOpen,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = modifier.height(36.dp)
                        ) {
                            Text("打开", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = {},
                            enabled = false,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = modifier.height(36.dp)
                        ) {
                            Text("敬请期待", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StoreSelfUpdateCard(
    storeUpdate: StoreSelfUpdate,
    downloadState: DownloadState,
    showDismissButton: Boolean,
    onUpdateClick: () -> Unit,
    onCancelClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "KJ 商店有新版本 v${storeUpdate.versionName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "当前 v${BuildConfig.VERSION_NAME} · ${Formatters.formatFileSize(storeUpdate.sizeBytes)} · 可自由选择是否更新",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }

            if (storeUpdate.releaseNotes.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = storeUpdate.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(12.dp))

            when (downloadState) {
                is DownloadState.Downloading -> {
                    val progress = downloadState.progress
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sizeText = if (downloadState.totalBytes > 0L) {
                            "${Formatters.formatFileSize(downloadState.downloadedBytes)} / ${Formatters.formatFileSize(downloadState.totalBytes)}"
                        } else {
                            Formatters.formatFileSize(downloadState.downloadedBytes)
                        }
                        Text(
                            text = "下载中：$sizeText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        TextButton(onClick = onCancelClick) {
                            Text("取消")
                        }
                    }
                }
                is DownloadState.Verifying -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "正在校验安装包 SHA-256…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                else -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(onClick = onUpdateClick) {
                            val label = if (downloadState is DownloadState.ReadyToInstall) {
                                "立即安装"
                            } else {
                                "更新商店"
                            }
                            Text(label)
                        }
                        if (showDismissButton) {
                            TextButton(onClick = onDismissClick) {
                                Text("暂不更新")
                            }
                        }
                        if (downloadState is DownloadState.Failed) {
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = onUpdateClick) {
                                Text("重试", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
