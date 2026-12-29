package com.leinegod.kjstore.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.leinegod.kjstore.BuildConfig
import com.leinegod.kjstore.data.settings.StoreSettings
import com.leinegod.kjstore.ui.StoreUiState
import com.leinegod.kjstore.ui.components.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: StoreUiState,
    onMirrorEnabledChange: (Boolean) -> Unit,
    onSaveMirrorPrefix: (String) -> Unit,
    onSaveCatalogUrl: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onClearCache: () -> Unit,
    onCheckStoreUpdate: () -> Unit,
    onStartStoreUpdate: () -> Unit,
    onOpenRepo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    var mirrorPrefixDraft by remember(settings.mirrorPrefix) {
        mutableStateOf(settings.mirrorPrefix)
    }
    var catalogUrlDraft by remember(settings.catalogUrl) {
        mutableStateOf(settings.catalogUrl)
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = "设置",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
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
            item(key = "mirror") {
                SettingsCard(title = "下载加速镜像") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "启用 GitHub 镜像加速",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "仅对 GitHub Release APK 下载链接生效",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = settings.mirrorEnabled,
                            onCheckedChange = onMirrorEnabledChange
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = mirrorPrefixDraft,
                        onValueChange = { mirrorPrefixDraft = it },
                        label = { Text("镜像前缀地址") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { onSaveMirrorPrefix(mirrorPrefixDraft) }) {
                            Text("保存前缀")
                        }
                        TextButton(
                            onClick = {
                                mirrorPrefixDraft = StoreSettings.DEFAULT_MIRROR_PREFIX
                                onSaveMirrorPrefix(StoreSettings.DEFAULT_MIRROR_PREFIX)
                            }
                        ) {
                            Text("恢复默认")
                        }
                    }
                }
            }

            item(key = "catalog") {
                SettingsCard(title = "目录清单源") {
                    Text(
                        text = "默认读取你的 GitHub Pages 公开清单，也可临时切换为局域网调试地址。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = catalogUrlDraft,
                        onValueChange = { catalogUrlDraft = it },
                        label = { Text("apps.json 地址") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onSaveCatalogUrl(catalogUrlDraft) }) {
                            Text("保存并刷新")
                        }
                        TextButton(
                            onClick = {
                                catalogUrlDraft = StoreSettings.DEFAULT_CATALOG_URL
                                onResetDefaults()
                            }
                        ) {
                            Text("全部恢复默认")
                        }
                    }
                }
            }

            item(key = "cache") {
                SettingsCard(title = "存储与缓存") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "已下载 APK 缓存",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = Formatters.formatFileSize(uiState.cacheSizeBytes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = onClearCache,
                            enabled = uiState.cacheSizeBytes > 0L
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("清理")
                        }
                    }
                }
            }

            item(key = "about") {
                SettingsCard(title = "关于 KJ 商店") {
                    Text(
                        text = "当前版本：v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "所有新版本均仅推送到商店展示提醒，由你自主决定是否更新移动端。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (uiState.hasStoreUpdate && uiState.storeSelfUpdate != null) {
                            Button(onClick = onStartStoreUpdate) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("更新到 v${uiState.storeSelfUpdate.versionName}")
                            }
                        } else {
                            FilledTonalButton(onClick = onCheckStoreUpdate) {
                                Text("检查商店更新")
                            }
                        }
                        OutlinedButton(onClick = onOpenRepo) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInBrowser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("仓库")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
