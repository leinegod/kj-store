package com.leinegod.kjstore.data.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.pm.PackageInfoCompat
import com.leinegod.kjstore.data.model.InstalledAppInfo
import java.io.File

class PackageInspector(private val context: Context) {
    private val packageManager: PackageManager = context.packageManager

    fun getInstalledInfo(packageName: String): InstalledAppInfo? {
        if (packageName.isBlank()) return null
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            InstalledAppInfo(
                packageName = packageName,
                versionCode = PackageInfoCompat.getLongVersionCode(info),
                versionName = info.versionName.orEmpty().ifBlank { "未知" }
            )
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    fun inspectAll(packageNames: Collection<String>): Map<String, InstalledAppInfo> {
        val result = mutableMapOf<String, InstalledAppInfo>()
        for (pkg in packageNames) {
            getInstalledInfo(pkg)?.let { result[pkg] = it }
        }
        return result
    }

    /**
     * Verifies the downloaded APK archive's declared package name matches [expectedPackageName].
     * Returns null on success, or a user-facing error message on mismatch/corruption.
     */
    fun verifyApkPackageName(apkFile: File, expectedPackageName: String): String? {
        if (!apkFile.exists()) return "安装包文件不存在，请重新下载"
        val info = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
            }
        } catch (_: Exception) {
            null
        } ?: return "安装包解析失败，可能已损坏"

        return if (info.packageName == expectedPackageName) {
            null
        } else {
            "安装包包名不匹配（预期 $expectedPackageName，实际 ${info.packageName}），已阻止安装"
        }
    }

    fun registerPackageReceiver(onChanged: (String?) -> Unit): BroadcastReceiver {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                onChanged(intent?.data?.schemeSpecificPart)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        return receiver
    }

    fun unregisterPackageReceiver(receiver: BroadcastReceiver?) {
        if (receiver == null) return
        runCatching { context.unregisterReceiver(receiver) }
    }
}
