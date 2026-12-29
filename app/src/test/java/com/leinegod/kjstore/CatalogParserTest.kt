package com.leinegod.kjstore

import com.leinegod.kjstore.data.repository.CatalogRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CatalogParserTest {
    @Test
    fun parsesCompleteCatalogAndIgnoresUnknownFields() {
        val raw = """
            {
              "schemaVersion": 1,
              "updatedAt": "2026-12-29T14:00:00+08:00",
              "futureField": "ignored",
              "store": {
                "name": "KJ 商店",
                "packageName": "com.leinegod.kjstore",
                "versionCode": 2,
                "versionName": "1.1.0",
                "downloadUrl": "https://github.com/leinegod/kj-store/releases/download/kj-store-v1.1.0/kj-store.apk",
                "sha256": "abc123",
                "sizeBytes": 4194304,
                "releaseNotes": "新增自更新",
                "extraStoreField": true
              },
              "apps": [
                {
                  "id": "demo-app",
                  "name": "示例应用",
                  "packageName": "com.example.demo",
                  "versionCode": 5,
                  "versionName": "1.1.3",
                  "tags": ["工具", "AI"],
                  "unknownAppMeta": 42
                }
              ]
            }
        """.trimIndent()

        val catalog = CatalogRepository.parseCatalog(raw)
        assertEquals(1, catalog.schemaVersion)
        assertNotNull(catalog.store)
        assertEquals(2L, catalog.store?.versionCode)
        assertEquals("1.1.0", catalog.store?.versionName)
        assertEquals(1, catalog.apps.size)
        val app = catalog.apps.first()
        assertEquals("demo-app", app.id)
        assertEquals("com.example.demo", app.packageName)
        assertEquals(5L, app.versionCode)
        assertEquals(listOf("工具", "AI"), app.tags)
        assertEquals("", app.downloadUrl)
    }
}
