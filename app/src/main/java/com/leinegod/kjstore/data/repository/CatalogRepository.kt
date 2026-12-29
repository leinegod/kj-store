package com.leinegod.kjstore.data.repository

import com.leinegod.kjstore.data.model.StoreCatalog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

sealed interface CatalogFetchResult {
    data class Fresh(val catalog: StoreCatalog) : CatalogFetchResult
    data class Cached(val catalog: StoreCatalog, val errorMessage: String) : CatalogFetchResult
    data class Error(val errorMessage: String) : CatalogFetchResult
}

class CatalogRepository(
    private val okHttpClient: OkHttpClient,
    private val cacheFile: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    suspend fun fetchCatalog(catalogUrl: String): CatalogFetchResult = withContext(ioDispatcher) {
        val url = catalogUrl.trim()
        if (url.isEmpty()) {
            return@withContext fallbackOrError("清单地址不能为空")
        }
        if (!url.startsWith("https://", ignoreCase = true)) {
            return@withContext fallbackOrError("出于安全考虑，清单地址仅支持 HTTPS")
        }

        try {
            val request = Request.Builder()
                .url(url)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", "application/json")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext fallbackOrError("获取清单失败（HTTP ${response.code}）")
                }
                val bodyText = response.body?.string()
                    ?: return@withContext fallbackOrError("清单响应为空")

                val catalog = parseCatalog(bodyText)
                runCatching {
                    cacheFile.parentFile?.mkdirs()
                    cacheFile.writeText(bodyText, Charsets.UTF_8)
                }
                CatalogFetchResult.Fresh(catalog)
            }
        } catch (e: Exception) {
            fallbackOrError(e.message?.takeIf { it.isNotBlank() } ?: "网络连接失败")
        }
    }

    private fun fallbackOrError(errorMessage: String): CatalogFetchResult {
        val cached = readCachedCatalog()
        return if (cached != null) {
            CatalogFetchResult.Cached(cached, errorMessage)
        } else {
            CatalogFetchResult.Error(errorMessage)
        }
    }

    fun readCachedCatalog(): StoreCatalog? {
        if (!cacheFile.exists()) return null
        return runCatching {
            parseCatalog(cacheFile.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    companion object {
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

        fun parseCatalog(jsonString: String): StoreCatalog {
            return json.decodeFromString(StoreCatalog.serializer(), jsonString)
        }
    }
}
