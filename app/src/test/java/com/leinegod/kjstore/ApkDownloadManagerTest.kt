package com.leinegod.kjstore

import com.leinegod.kjstore.data.download.ApkDownloadManager
import com.leinegod.kjstore.data.model.DownloadState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest

@OptIn(ExperimentalCoroutinesApi::class)
class ApkDownloadManagerTest {
    private lateinit var server: MockWebServer
    private lateinit var tempDir: File
    private lateinit var manager: ApkDownloadManager

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        tempDir = Files.createTempDirectory("kjstore_dl_test").toFile()
        manager = ApkDownloadManager(
            okHttpClient = OkHttpClient(),
            apkDir = tempDir
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
        tempDir.deleteRecursively()
    }

    @Test
    fun downloadsAndVerifiesMatchingSha256() = runTest {
        val payload = "KJ_STORE_FAKE_APK_PAYLOAD_1234567890".repeat(256).toByteArray()
        val expectedHash = sha256(payload)
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(payload)))

        val url = server.url("/demo.apk").toString()
        val result = manager.downloadAndVerify("demo", "demo-v1.apk", url, expectedHash)

        assertTrue(result.isSuccess)
        val file = result.getOrThrow()
        assertTrue(file.exists())
        assertEquals(payload.size.toLong(), file.length())
        assertTrue(manager.states.value["demo"] is DownloadState.ReadyToInstall)
        assertFalse(File(tempDir, "demo-v1.apk.part").exists())
    }

    @Test
    fun rejectsMismatchedSha256AndCleansUpPartFile() = runTest {
        val payload = "tampered-content".toByteArray()
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(payload)))

        val url = server.url("/bad.apk").toString()
        val result = manager.downloadAndVerify(
            "bad",
            "bad-v1.apk",
            url,
            "0".repeat(64)
        )

        assertTrue(result.isFailure)
        assertFalse(File(tempDir, "bad-v1.apk").exists())
        assertFalse(File(tempDir, "bad-v1.apk.part").exists())
        assertTrue(manager.states.value["bad"] is DownloadState.Failed)
    }

    @Test
    fun handlesHttpErrorCleanly() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))
        val url = server.url("/missing.apk").toString()
        val result = manager.downloadAndVerify("miss", "miss-v1.apk", url, "a".repeat(64))

        assertTrue(result.isFailure)
        assertTrue(manager.states.value["miss"] is DownloadState.Failed)
    }

    @Test
    fun rejectsMissingOrInvalidSha256BeforeDownload() = runTest {
        val url = server.url("/nocheck.apk").toString()
        val emptyResult = manager.downloadAndVerify("empty", "empty-v1.apk", url, "")
        assertTrue(emptyResult.isFailure)
        assertTrue(manager.states.value["empty"] is DownloadState.Failed)

        val shortResult = manager.downloadAndVerify("short", "short-v1.apk", url, "abc123")
        assertTrue(shortResult.isFailure)
        assertTrue(manager.states.value["short"] is DownloadState.Failed)
    }

    @Test
    fun fallsBackToNextUrlWhenPrimaryFails() = runTest {
        val payload = "VALID_FALLBACK_APK_DATA".repeat(128).toByteArray()
        val expectedHash = sha256(payload)
        server.enqueue(MockResponse().setResponseCode(502))
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(payload)))

        val primary = server.url("/primary.apk").toString()
        val backup = server.url("/backup.apk").toString()
        val result = manager.downloadAndVerifyWithFallback(
            key = "fb",
            fileName = "fb-v1.apk",
            candidateUrls = listOf(primary, backup),
            expectedSha256 = expectedHash
        )

        assertTrue(result.isSuccess)
        assertEquals(payload.size.toLong(), result.getOrThrow().length())
        assertTrue(manager.states.value["fb"] is DownloadState.ReadyToInstall)
    }

    private fun sha256(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }
}
