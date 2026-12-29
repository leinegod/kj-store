package com.leinegod.kjstore.data.model

import kotlinx.serialization.Serializable

@Serializable
data class StoreCatalog(
    val schemaVersion: Int = 1,
    val updatedAt: String = "",
    val store: StoreSelfUpdate? = null,
    val apps: List<AppEntry> = emptyList()
)

@Serializable
data class StoreSelfUpdate(
    val name: String = "KJ 商店",
    val packageName: String = "com.leinegod.kjstore",
    val versionCode: Long = 0,
    val versionName: String = "",
    val downloadUrl: String = "",
    val sha256: String = "",
    val sizeBytes: Long = 0,
    val releasedAt: String = "",
    val releaseNotes: String = ""
)

@Serializable
data class AppEntry(
    val id: String,
    val name: String,
    val tagline: String = "",
    val description: String = "",
    val packageName: String,
    val iconUrl: String = "",
    val accentColor: String = "#2563EB",
    val tags: List<String> = emptyList(),
    val versionCode: Long = 0,
    val versionName: String = "",
    val minSdk: Int = 26,
    val downloadUrl: String = "",
    val sha256: String = "",
    val sizeBytes: Long = 0,
    val releasedAt: String = "",
    val releaseNotes: String = "",
    val sourceUrl: String = ""
)

data class InstalledAppInfo(
    val packageName: String,
    val versionCode: Long,
    val versionName: String
)

enum class InstallStatus {
    PENDING_RELEASE,
    NOT_INSTALLED,
    UP_TO_DATE,
    UPDATE_AVAILABLE
}

data class AppWithStatus(
    val app: AppEntry,
    val installed: InstalledAppInfo?,
    val status: InstallStatus
)

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : DownloadState {
        val progress: Float?
            get() = if (totalBytes > 0L) {
                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                null
            }
    }
    data object Verifying : DownloadState
    data class ReadyToInstall(val filePath: String) : DownloadState
    data class Failed(val message: String) : DownloadState
}

object VersionEvaluator {
    fun evaluate(app: AppEntry, installed: InstalledAppInfo?): InstallStatus {
        if (app.downloadUrl.isBlank()) {
            return InstallStatus.PENDING_RELEASE
        }
        if (installed == null) {
            return InstallStatus.NOT_INSTALLED
        }
        return if (app.versionCode > installed.versionCode) {
            InstallStatus.UPDATE_AVAILABLE
        } else {
            InstallStatus.UP_TO_DATE
        }
    }

    fun hasStoreUpdate(store: StoreSelfUpdate?, currentVersionCode: Long): Boolean {
        return store != null &&
            store.downloadUrl.isNotBlank() &&
            store.versionCode > currentVersionCode
    }
}
