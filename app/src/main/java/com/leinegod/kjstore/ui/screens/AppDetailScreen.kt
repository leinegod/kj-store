package com.leinegod.kjstore.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.leinegod.kjstore.data.model.AppWithStatus
import com.leinegod.kjstore.data.model.DownloadState
import com.leinegod.kjstore.data.model.InstallStatus
import com.leinegod.kjstore.ui.components.Formatters
import com.leinegod.kjstore.ui.components.RemoteAppIcon

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppDetailScreen(
    item: AppWithStatus,
    downloadState: DownloadState,
    onBack: () -> Unit,
    onDownloadOrUpdate: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpenApp: () -> Unit,
    onUninstallApp: () -> Unit,
    onOpenSourceUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val app = item.app
    val installed = item.installed

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(app.name, maxLines = 1) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "hero") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RemoteAppIcon(
                        name = app.name,
                        iconUrl = app.iconUrl,
                        accentHex = app.accentColor,
                        size = 76.dp,
                        cornerRadius = 20.dp
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (app.tagline.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = app.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (app.tags.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                app.tags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "version_banner") {
                val (label, container, content) = when (item.status) {
                    InstallStatus.UPDATE_AVAILABLE -> Triple(
                        "发现新版本：已装 v${installed?.versionName} → 商店 v${app.versionName}（可自主选择是否更新）",
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    InstallStatus.UP_TO_DATE -> Triple(
                        "当前已安装最新版本：${Formatters.formatVersionLabel(installed?.versionName.orEmpty(), installed?.versionCode ?: 0L)}",
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    InstallStatus.NOT_INSTALLED -> Triple(
                        "尚未安装此作品，点击下方按钮下载并安装",
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    InstallStatus.PENDING_RELEASE -> Triple(
                        if (installed != null) {
                            "本机已安装 v${installed.versionName}，商店端尚未上传对应 APK 安装包"
                        } else {
                            "商店端尚未上传 APK，使用电脑端 publish 工具发布后即可下载"
                        },
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = container,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = content,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            item(key = "actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val detail = if (downloadState.totalBytes > 0L) {
                                    "已下载 ${Formatters.formatFileSize(downloadState.downloadedBytes)} / ${Formatters.formatFileSize(downloadState.totalBytes)}"
                                } else {
                                    "已下载 ${Formatters.formatFileSize(downloadState.downloadedBytes)}"
                                }
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = onCancelDownload) {
                                    Text("取消下载")
                                }
                            }
                        }
                        is DownloadState.Verifying -> {
                            FilledTonalButton(
                                onClick = {},
                                enabled = false,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("正在校验 SHA-256 完整性…")
                            }
                        }
                        is DownloadState.ReadyToInstall -> {
                            Button(
                                onClick = onDownloadOrUpdate,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("继续安装已下载的安装包")
                            }
                        }
                        else -> {
                            if (item.status == InstallStatus.UPDATE_AVAILABLE) {
                                Button(
                                    onClick = onDownloadOrUpdate,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("更新到 v${app.versionName}")
                                }
                            } else if (item.status == InstallStatus.NOT_INSTALLED) {
                                Button(
                                    onClick = onDownloadOrUpdate,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("下载并安装 (${Formatters.formatFileSize(app.sizeBytes)})")
                                }
                            } else if (item.status == InstallStatus.PENDING_RELEASE && installed == null) {
                                FilledTonalButton(
                                    onClick = {},
                                    enabled = false,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("待上架 APK")
                                }
                            }
                        }
                    }

                    if (downloadState is DownloadState.Failed) {
                        Text(
                            text = downloadState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    if (installed != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenApp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("打开应用")
                            }
                            OutlinedButton(
                                onClick = onUninstallApp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("卸载")
                            }
                        }
                    }
                }
            }

            item(key = "stats") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        InfoMetric(
                            label = "最新版本",
                            value = if (app.versionName.isNotBlank()) "v${app.versionName}" else "-"
                        )
                        InfoMetric(
                            label = "安装包体积",
                            value = Formatters.formatFileSize(app.sizeBytes)
                        )
                        InfoMetric(
                            label = "发布日期",
                            value = app.releasedAt.ifBlank { "-" }
                        )
                        InfoMetric(
                            label = "最低系统",
                            value = "API ${app.minSdk}"
                        )
                    }
                }
            }

            if (app.releaseNotes.isNotBlank()) {
                item(key = "notes") {
                    DetailSectionCard(title = "本次更新日志") {
                        Text(
                            text = app.releaseNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (app.description.isNotBlank()) {
                item(key = "description") {
                    DetailSectionCard(title = "作品介绍") {
                        Text(
                            text = app.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "tech") {
                DetailSectionCard(title = "技术与校验信息") {
                    TechRow(label = "包名", value = app.packageName, monospace = true)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    TechRow(
                        label = "SHA-256",
                        value = if (app.sha256.isNotBlank()) Formatters.shortSha256(app.sha256) else "尚未提供",
                        monospace = true
                    )
                    if (app.sourceUrl.isNotBlank()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        TextButton(
                            onClick = { onOpenSourceUrl(app.sourceUrl) },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInBrowser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("查看项目 / 仓库主页")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun InfoMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun TechRow(
    label: String,
    value: String,
    monospace: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
            fontWeight = FontWeight.Medium
        )
    }
}
