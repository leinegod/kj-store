package com.leinegod.kjstore

import com.leinegod.kjstore.data.model.AppEntry
import com.leinegod.kjstore.data.model.InstallStatus
import com.leinegod.kjstore.data.model.InstalledAppInfo
import com.leinegod.kjstore.data.model.StoreSelfUpdate
import com.leinegod.kjstore.data.model.VersionEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionEvaluatorTest {
    private val sampleApp = AppEntry(
        id = "milk-frog-arena",
        name = "奶蛙竞技场",
        packageName = "com.milkfrog.arena",
        versionCode = 5,
        versionName = "1.1.3",
        downloadUrl = "https://github.com/leinegod/kj-store/releases/download/milk-frog-arena-v1.1.3/app.apk"
    )

    @Test
    fun pendingWhenDownloadUrlIsEmpty() {
        val pending = sampleApp.copy(downloadUrl = "")
        assertEquals(InstallStatus.PENDING_RELEASE, VersionEvaluator.evaluate(pending, null))
        assertEquals(
            InstallStatus.PENDING_RELEASE,
            VersionEvaluator.evaluate(pending, InstalledAppInfo("com.milkfrog.arena", 4, "1.1.2"))
        )
    }

    @Test
    fun notInstalledWhenInstalledInfoMissing() {
        assertEquals(InstallStatus.NOT_INSTALLED, VersionEvaluator.evaluate(sampleApp, null))
    }

    @Test
    fun updateAvailableWhenRemoteVersionCodeIsHigher() {
        val installed = InstalledAppInfo("com.milkfrog.arena", 4, "1.1.2")
        assertEquals(InstallStatus.UPDATE_AVAILABLE, VersionEvaluator.evaluate(sampleApp, installed))
    }

    @Test
    fun upToDateWhenSameOrHigherLocalVersionCode() {
        val same = InstalledAppInfo("com.milkfrog.arena", 5, "1.1.3")
        val newer = InstalledAppInfo("com.milkfrog.arena", 6, "1.2.0")
        assertEquals(InstallStatus.UP_TO_DATE, VersionEvaluator.evaluate(sampleApp, same))
        assertEquals(InstallStatus.UP_TO_DATE, VersionEvaluator.evaluate(sampleApp, newer))
    }

    @Test
    fun storeSelfUpdateRespectsUrlAndVersionCode() {
        val noUrl = StoreSelfUpdate(versionCode = 2, versionName = "1.1.0", downloadUrl = "")
        val older = StoreSelfUpdate(versionCode = 1, versionName = "1.0.0", downloadUrl = "https://example.com/a.apk")
        val newer = StoreSelfUpdate(versionCode = 2, versionName = "1.1.0", downloadUrl = "https://example.com/a.apk")

        assertFalse(VersionEvaluator.hasStoreUpdate(null, 1))
        assertFalse(VersionEvaluator.hasStoreUpdate(noUrl, 1))
        assertFalse(VersionEvaluator.hasStoreUpdate(older, 1))
        assertTrue(VersionEvaluator.hasStoreUpdate(newer, 1))
    }
}
