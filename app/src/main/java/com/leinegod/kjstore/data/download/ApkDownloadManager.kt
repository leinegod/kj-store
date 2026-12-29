package com.leinegod.kjstore.data.download

import com.leinegod.kjstore.data.model.DownloadState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

class ApkDownloadManager(
    private val okHttpClient: OkHttpClient,
    private val apkDir: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val _states = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    val states: StateFlow<Map<String, DownloadState>> = _states.asStateFlow()

    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val cancelledKeys = ConcurrentHashMap.newKeySet<String>()

    suspend fun downloadAndVerify(
        key: String,
        fileName: String,
        url: String,
        expectedSha256: String
    ): Result<File> = withContext(ioDispatcher) {
        if (url.isBlank()) {
            val msg = "下载地址为空，作品尚未上架 APK"
            updateState(key, DownloadState.Failed(msg))
            return@withContext Result.failure(IllegalArgumentException(msg))
        }

        cancelledKeys.remove(key)
        apkDir.mkdirs()

        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val targetFile = File(apkDir, safeName)
        val partFile = File(apkDir, "$safeName.part")
        if (partFile.exists()) {
            partFile.delete()
        }

        updateState(key, DownloadState.Downloading(downloadedBytes = 0L, totalBytes = -1L))

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "KJStore-Android/1.0")
            .build()

        val call = okHttpClient.newCall(request)
        activeCalls[key] = call

        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val msg = "下载失败（HTTP ${response.code}）"
                    partFile.delete()
                    updateState(key, DownloadState.Failed(msg))
                    return@withContext Result.failure(IOException(msg))
                }

                val body = response.body ?: run {
                    val msg = "下载响应为空"
                    partFile.delete()
                    updateState(key, DownloadState.Failed(msg))
                    return@withContext Result.failure(IOException(msg))
                }

                val totalBytes = body.contentLength()
                var downloadedBytes = 0L
                var lastEmitMs = 0L
                val buffer = ByteArray(16 * 1024)

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            if (cancelledKeys.contains(key)) {
                                throw CancellationException("Download cancelled")
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 100L || (totalBytes > 0L && downloadedBytes >= totalBytes)) {
                                lastEmitMs = now
                                updateState(
                                    key,
                                    DownloadState.Downloading(downloadedBytes, totalBytes)
                                )
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (cancelledKeys.contains(key)) {
                partFile.delete()
                updateState(key, DownloadState.Idle)
                return@withContext Result.failure(CancellationException("Download cancelled"))
            }

            updateState(key, DownloadState.Verifying)
            val normalizedExpected = expectedSha256.trim().lowercase()
            if (normalizedExpected.isNotEmpty()) {
                val actualSha256 = computeSha256Hex(partFile)
                if (actualSha256 != normalizedExpected) {
                    partFile.delete()
                    val msg = "文件校验失败（SHA-256 不匹配），已自动清理"
                    updateState(key, DownloadState.Failed(msg))
                    return@withContext Result.failure(SecurityException(msg))
                }
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            updateState(key, DownloadState.ReadyToInstall(targetFile.absolutePath))
            Result.success(targetFile)
        } catch (e: CancellationException) {
            partFile.delete()
            updateState(key, DownloadState.Idle)
            Result.failure(e)
        } catch (e: Exception) {
            partFile.delete()
            if (cancelledKeys.contains(key)) {
                updateState(key, DownloadState.Idle)
                Result.failure(CancellationException("Download cancelled"))
            } else {
                val msg = e.message?.takeIf { it.isNotBlank() } ?: "下载中断，请检查网络或镜像设置"
                updateState(key, DownloadState.Failed(msg))
                Result.failure(e)
            }
        } finally {
            activeCalls.remove(key)
            cancelledKeys.remove(key)
        }
    }

    fun cancel(key: String) {
        cancelledKeys.add(key)
        activeCalls.remove(key)?.cancel()
        updateState(key, DownloadState.Idle)
    }

    fun clearState(key: String) {
        updateState(key, DownloadState.Idle)
    }

    fun getCacheSizeBytes(): Long {
        if (!apkDir.exists()) return 0L
        return apkDir.walkTopDown()
            .filter { it.isFile }
            .sumOf { it.length() }
    }

    fun clearCache(): Long {
        val before = getCacheSizeBytes()
        if (apkDir.exists()) {
            apkDir.listFiles()?.forEach { file ->
                if (!file.name.endsWith(".part") || activeCalls.isEmpty()) {
                    file.deleteRecursively()
                }
            }
        }
        _states.update { current ->
            current.filterValues {
                it is DownloadState.Downloading || it is DownloadState.Verifying
            }
        }
        return before
    }

    private fun updateState(key: String, state: DownloadState) {
        _states.update { map ->
            if (state is DownloadState.Idle) {
                map - key
            } else {
                map + (key to state)
            }
        }
    }

    companion object {
        const val STORE_SELF_DOWNLOAD_KEY = "__kj_store_self__"

        fun computeSha256Hex(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
