package com.leinegod.kjstore

import com.leinegod.kjstore.data.settings.MirrorUrlResolver
import org.junit.Assert.assertEquals
import org.junit.Test

class MirrorUrlResolverTest {
    private val releaseUrl = "https://github.com/leinegod/kj-store/releases/download/v1.0.0/app.apk"

    @Test
    fun returnsOriginalWhenDisabled() {
        val result = MirrorUrlResolver.resolve(releaseUrl, false, "https://ghfast.top/")
        assertEquals(releaseUrl, result)
    }

    @Test
    fun rewritesGitHubUrlsAndNormalizesTrailingSlash() {
        val result = MirrorUrlResolver.resolve(releaseUrl, true, "https://ghfast.top")
        assertEquals("https://ghfast.top/$releaseUrl", result)

        val rawUrl = "https://raw.githubusercontent.com/leinegod/repo/main/a.apk"
        assertEquals(
            "https://ghfast.top/$rawUrl",
            MirrorUrlResolver.resolve(rawUrl, true, "https://ghfast.top/")
        )
    }

    @Test
    fun doesNotDoublePrefix() {
        val prefixed = "https://ghfast.top/$releaseUrl"
        assertEquals(prefixed, MirrorUrlResolver.resolve(prefixed, true, "https://ghfast.top/"))
    }

    @Test
    fun leavesNonGitHubUrlsUntouched() {
        val customUrl = "https://cdn.example.com/apps/demo.apk"
        assertEquals(customUrl, MirrorUrlResolver.resolve(customUrl, true, "https://ghfast.top/"))
    }
}
