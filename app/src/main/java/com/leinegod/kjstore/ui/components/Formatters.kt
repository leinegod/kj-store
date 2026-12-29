package com.leinegod.kjstore.ui.components

import java.util.Locale

object Formatters {
    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "未知"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatVersionLabel(versionName: String, versionCode: Long): String {
        return when {
            versionName.isNotBlank() && versionCode > 0L -> "v$versionName ($versionCode)"
            versionName.isNotBlank() -> "v$versionName"
            versionCode > 0L -> "build $versionCode"
            else -> "未知版本"
        }
    }

    fun shortSha256(sha256: String): String {
        val clean = sha256.trim()
        if (clean.length <= 16) return clean
        return "${clean.take(8)}…${clean.takeLast(8)}"
    }
}
