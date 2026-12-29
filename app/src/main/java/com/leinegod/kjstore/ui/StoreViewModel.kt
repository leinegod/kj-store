package com.leinegod.kjstore.ui

import android.app.Application
import android.content.BroadcastReceiver
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.leinegod.kjstore.BuildConfig
import com.leinegod.kjstore.data.download.ApkDownloadManager
import com.leinegod.kjstore.data.install.ApkInstaller
import com.leinegod.kjstore.data.install.InstallLaunchResult
import com.leinegod.kjstore.data.model.AppEntry
import com.leinegod.kjstore.data.model.AppWithStatus
import com.leinegod.kjstore.data.model.DownloadState
import com.leinegod.kjstore.data.model.InstallStatus
import com.leinegod.kjstore.data.model.StoreCatalog
import com.leinegod.kjstore.data.model.StoreSelfUpdate
import com.leinegod.kjstore.data.model.VersionEvaluator
import com.leinegod.kjstore.data.repository.CatalogFetchResult
import com.leinegod.kjstore.data.repository.CatalogRepository
import com.leinegod.kjstore.data.settings.DownloadUrlPlanner
import com.leinegod.kjstore.data.settings.SettingsRepository
import com.leinegod.kjstore.data.settings.StoreSettings
import com.leinegod.kjstore.data.system.PackageInspector
import com.leinegod.kjstore.ui.components.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

enum class StoreTab {
    DISCOVER,
    UPDATES,
    SETTINGS
}

data class StoreUiState(
    val isLoading: Boolean = false,
    val isOfflineCache: Boolean = false,
    val errorMessage: String? = null,
    val catalog: StoreCatalog? = null,
    val appsWithStatus: List<AppWithStatus> = emptyList(),
    val storeSelfUpdate: StoreSelfUpdate? = null,
    val hasStoreUpdate: Boolean = false,
    val showStoreUpdateBanner: Boolean = false,
    val downloads: Map<String, DownloadState> = emptyMap(),
    val settings: StoreSettings = StoreSettings(),
    val cacheSizeBytes: Long = 0L,
    val selectedTab: StoreTab = StoreTab.DISCOVER,
    val selectedTag: String? = null,
    val selectedAppId: String? = null,
    val showInstallPermissionDialog: Boolean = false,
    val snackbarMessage: String? = null
) {
    val updatableCount: Int
        get() = appsWithStatus.count { it.status == InstallStatus.UPDATE_AVAILABLE } +
            if (hasStoreUpdate) 1 else 0

    val selectedApp: AppWithStatus?
        get() = selectedAppId?.let { id -> appsWithStatus.find { it.app.id == id } }

    val storeDownloadState: DownloadState
        get() = downloads[ApkDownloadManager.STORE_SELF_DOWNLOAD_KEY] ?: DownloadState.Idle
}

class StoreViewModel(application: Application) : AndroidViewModel(application) {
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val settingsRepository = SettingsRepository(application)
    private val catalogRepository = CatalogRepository(
        okHttpClient = okHttpClient,
        cacheFile = File(application.filesDir, "catalog_cache.json")
    )
    private val packageInspector = PackageInspector(application)
    private val downloadManager = ApkDownloadManager(
        okHttpClient = okHttpClient,
        apkDir = File(application.cacheDir, "apks")
    )
    private val apkInstaller = ApkInstaller(application)

    private var packageReceiver: BroadcastReceiver? = null
    private var pendingInstallFile: File? = null
    private var pendingInstallPackageName: String? = null
    private var pendingInstallKey: String? = null

    private val _uiState = MutableStateFlow(
        StoreUiState(
            settings = settingsRepository.settings.value,
            cacheSizeBytes = downloadManager.getCacheSizeBytes()
        )
    )
    val uiState: StateFlow<StoreUiState> = _uiState.asStateFlow()

    init {
        packageReceiver = packageInspector.registerPackageReceiver {
            refreshInstalledStates()
        }

        viewModelScope.launch {
            settingsRepository.settings.collect { newSettings ->
                _uiState.update { state ->
                    val hasUpdate = VersionEvaluator.hasStoreUpdate(
                        state.storeSelfUpdate,
                        BuildConfig.VERSION_CODE.toLong()
                    )
                    state.copy(
                        settings = newSettings,
                        hasStoreUpdate = hasUpdate,
                        showStoreUpdateBanner = hasUpdate &&
                            (state.storeSelfUpdate?.versionCode != newSettings.dismissedStoreVersionCode)
                    )
                }
            }
        }

        viewModelScope.launch {
            downloadManager.states.collect { dlStates ->
                _uiState.update {
                    it.copy(
                        downloads = dlStates,
                        cacheSizeBytes = downloadManager.getCacheSizeBytes()
                    )
                }
            }
        }

        // Load cached catalog immediately for instant UI, then fetch fresh copy.
        catalogRepository.readCachedCatalog()?.let { cached ->
            applyCatalog(cached, isOffline = true, errorMsg = null)
        }
        refreshCatalog()
    }

    override fun onCleared() {
        super.onCleared()
        packageInspector.unregisterPackageReceiver(packageReceiver)
        packageReceiver = null
    }

    fun selectTab(tab: StoreTab) {
        _uiState.update { it.copy(selectedTab = tab, selectedAppId = null) }
    }

    fun selectTag(tag: String?) {
        _uiState.update { state ->
            val next = if (tag == null || state.selectedTag == tag) null else tag
            state.copy(selectedTag = next)
        }
    }

    fun shareStore() {
        val text = "推荐你试试「KJ 商店」，可以直接下载和更新全部原创 Android 作品：\n${StoreSettings.STORE_SHARE_URL}"
        if (!apkInstaller.shareText("分享 KJ 商店", text)) {
            emitSnackbar("无法唤起系统分享菜单")
        }
    }

    fun openAppDetail(appId: String) {
        _uiState.update { it.copy(selectedAppId = appId) }
    }

    fun closeAppDetail() {
        _uiState.update { it.copy(selectedAppId = null) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun refreshCatalog(showFeedbackOnSuccess: Boolean = false) {
        val url = settingsRepository.settings.value.catalogUrl
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = catalogRepository.fetchCatalog(url)) {
                is CatalogFetchResult.Fresh -> {
                    applyCatalog(result.catalog, isOffline = false, errorMsg = null)
                    if (showFeedbackOnSuccess) {
                        val updateCount = _uiState.value.updatableCount
                        val msg = if (updateCount > 0) {
                            "已刷新，发现 $updateCount 项可更新（请自主选择是否更新）"
                        } else {
                            "已刷新，当前全部为最新版本"
                        }
                        emitSnackbar(msg)
                    }
                }
                is CatalogFetchResult.Cached -> {
                    applyCatalog(result.catalog, isOffline = true, errorMsg = result.errorMessage)
                    if (showFeedbackOnSuccess) {
                        emitSnackbar("刷新失败，当前展示本地缓存：${result.errorMessage}")
                    }
                }
                is CatalogFetchResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isOfflineCache = false,
                            errorMessage = result.errorMessage
                        )
                    }
                    if (showFeedbackOnSuccess) {
                        emitSnackbar("刷新失败：${result.errorMessage}")
                    }
                }
            }
        }
    }

    private fun applyCatalog(catalog: StoreCatalog, isOffline: Boolean, errorMsg: String?) {
        val packageNames = catalog.apps.map { it.packageName }.toSet()
        val installedMap = packageInspector.inspectAll(packageNames)
        val combined = catalog.apps.map { entry ->
            val installed = installedMap[entry.packageName]
            AppWithStatus(
                app = entry,
                installed = installed,
                status = VersionEvaluator.evaluate(entry, installed)
            )
        }
        val selfUpdate = catalog.store
        val hasStoreUpdate = VersionEvaluator.hasStoreUpdate(
            selfUpdate,
            BuildConfig.VERSION_CODE.toLong()
        )
        val dismissedVersion = settingsRepository.settings.value.dismissedStoreVersionCode
        _uiState.update {
            it.copy(
                isLoading = false,
                isOfflineCache = isOffline,
                errorMessage = errorMsg,
                catalog = catalog,
                appsWithStatus = combined,
                storeSelfUpdate = selfUpdate,
                hasStoreUpdate = hasStoreUpdate,
                showStoreUpdateBanner = hasStoreUpdate && selfUpdate?.versionCode != dismissedVersion,
                cacheSizeBytes = downloadManager.getCacheSizeBytes()
            )
        }
    }

    fun refreshInstalledStates() {
        val currentCatalog = _uiState.value.catalog ?: return
        applyCatalog(
            catalog = currentCatalog,
            isOffline = _uiState.value.isOfflineCache,
            errorMsg = _uiState.value.errorMessage
        )
    }

    fun onAppResumed() {
        refreshInstalledStates()
        val pending = pendingInstallFile
        val expectedPkg = pendingInstallPackageName
        val key = pendingInstallKey
        if (pending != null && expectedPkg != null && apkInstaller.canInstallPackages()) {
            pendingInstallFile = null
            pendingInstallPackageName = null
            pendingInstallKey = null
            _uiState.update { it.copy(showInstallPermissionDialog = false) }
            triggerSystemInstall(pending, expectedPkg, key)
        }
    }

    fun startAppDownload(app: AppEntry) {
        if (app.downloadUrl.isBlank()) {
            emitSnackbar("该作品即将上架，敬请期待")
            return
        }
        val currentDownload = _uiState.value.downloads[app.id]
        if (currentDownload is DownloadState.ReadyToInstall) {
            val existing = File(currentDownload.filePath)
            if (existing.exists()) {
                triggerSystemInstall(existing, app.packageName, app.id)
                return
            }
        }

        val currentSettings = settingsRepository.settings.value
        val candidateUrls = DownloadUrlPlanner.buildCandidates(
            rawUrl = app.downloadUrl,
            mirrorEnabled = currentSettings.mirrorEnabled,
            primaryMirrorPrefix = currentSettings.mirrorPrefix
        )
        val fileName = "${app.id}-v${app.versionCode}.apk"

        viewModelScope.launch {
            val result = downloadManager.downloadAndVerifyWithFallback(
                key = app.id,
                fileName = fileName,
                candidateUrls = candidateUrls,
                expectedSha256 = app.sha256
            )
            result.onSuccess { file ->
                triggerSystemInstall(file, app.packageName, app.id)
            }.onFailure { err ->
                if (err !is kotlinx.coroutines.CancellationException) {
                    emitSnackbar(err.message ?: "下载失败，请稍后重试")
                }
            }
        }
    }

    fun startStoreSelfUpdate() {
        val selfUpdate = _uiState.value.storeSelfUpdate ?: return
        if (selfUpdate.downloadUrl.isBlank()) {
            emitSnackbar("商店新版本即将上线，敬请期待")
            return
        }
        val currentDownload = _uiState.value.storeDownloadState
        if (currentDownload is DownloadState.ReadyToInstall) {
            val existing = File(currentDownload.filePath)
            if (existing.exists()) {
                triggerSystemInstall(
                    existing,
                    BuildConfig.APPLICATION_ID,
                    ApkDownloadManager.STORE_SELF_DOWNLOAD_KEY
                )
                return
            }
        }

        val currentSettings = settingsRepository.settings.value
        val candidateUrls = DownloadUrlPlanner.buildCandidates(
            rawUrl = selfUpdate.downloadUrl,
            mirrorEnabled = currentSettings.mirrorEnabled,
            primaryMirrorPrefix = currentSettings.mirrorPrefix
        )
        val fileName = "kj-store-v${selfUpdate.versionCode}.apk"

        viewModelScope.launch {
            val result = downloadManager.downloadAndVerifyWithFallback(
                key = ApkDownloadManager.STORE_SELF_DOWNLOAD_KEY,
                fileName = fileName,
                candidateUrls = candidateUrls,
                expectedSha256 = selfUpdate.sha256
            )
            result.onSuccess { file ->
                triggerSystemInstall(
                    file,
                    BuildConfig.APPLICATION_ID,
                    ApkDownloadManager.STORE_SELF_DOWNLOAD_KEY
                )
            }.onFailure { err ->
                if (err !is kotlinx.coroutines.CancellationException) {
                    emitSnackbar(err.message ?: "商店更新下载失败")
                }
            }
        }
    }

    fun cancelDownload(key: String) {
        downloadManager.cancel(key)
    }

    fun dismissStoreUpdateBanner() {
        val versionCode = _uiState.value.storeSelfUpdate?.versionCode ?: return
        settingsRepository.dismissStoreUpdate(versionCode)
        emitSnackbar("已暂缓提醒，随时可在「更新」或「设置」中更新商店")
    }

    private fun triggerSystemInstall(
        apkFile: File,
        expectedPackageName: String,
        downloadKey: String?
    ) {
        val pkgError = packageInspector.verifyApkPackageName(apkFile, expectedPackageName)
        if (pkgError != null) {
            apkFile.delete()
            if (downloadKey != null) {
                downloadManager.clearState(downloadKey)
            }
            emitSnackbar(pkgError)
            return
        }

        when (val result = apkInstaller.installApk(apkFile)) {
            InstallLaunchResult.Launched -> Unit
            InstallLaunchResult.NeedsPermission -> {
                pendingInstallFile = apkFile
                pendingInstallPackageName = expectedPackageName
                pendingInstallKey = downloadKey
                _uiState.update { it.copy(showInstallPermissionDialog = true) }
            }
            is InstallLaunchResult.Error -> {
                emitSnackbar(result.message)
            }
        }
    }

    fun createUnknownSourcesIntent() = apkInstaller.createUnknownSourcesIntent()

    fun dismissInstallPermissionDialog() {
        pendingInstallFile = null
        pendingInstallPackageName = null
        pendingInstallKey = null
        _uiState.update { it.copy(showInstallPermissionDialog = false) }
    }

    fun launchInstalledApp(packageName: String) {
        if (!apkInstaller.launchApp(packageName)) {
            emitSnackbar("无法打开该应用（可能没有可启动的主界面）")
        }
    }

    fun uninstallInstalledApp(packageName: String) {
        if (!apkInstaller.uninstallApp(packageName)) {
            emitSnackbar("无法唤起系统卸载界面")
        }
    }

    fun openExternalUrl(url: String) {
        if (!apkInstaller.openBrowserUrl(url)) {
            emitSnackbar("无法打开浏览器链接")
        }
    }

    fun updateMirrorEnabled(enabled: Boolean) {
        settingsRepository.updateMirrorEnabled(enabled)
    }

    fun updateMirrorPrefix(prefix: String) {
        if (settingsRepository.updateMirrorPrefix(prefix)) {
            emitSnackbar("已保存加速节点前缀")
        } else {
            emitSnackbar("出于安全考虑，加速前缀必须以 https:// 开头")
        }
    }

    fun updateCatalogUrl(url: String) {
        if (settingsRepository.updateCatalogUrl(url)) {
            refreshCatalog(showFeedbackOnSuccess = true)
        } else {
            emitSnackbar("出于安全考虑，清单地址必须以 https:// 开头")
        }
    }

    fun resetSettingsDefaults() {
        settingsRepository.resetDefaults()
        emitSnackbar("已恢复默认设置")
        refreshCatalog()
    }

    fun clearApkCache() {
        val freed = downloadManager.clearCache()
        _uiState.update { it.copy(cacheSizeBytes = downloadManager.getCacheSizeBytes()) }
        emitSnackbar("已清理安装包缓存 ${Formatters.formatFileSize(freed)}")
    }

    private fun emitSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }
}
