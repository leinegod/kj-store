package com.leinegod.kjstore.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private object IconCache {
    val memory = LruCache<String, ImageBitmap>(48)
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun keyFor(url: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(url.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}

@Composable
fun RemoteAppIcon(
    name: String,
    iconUrl: String,
    accentHex: String,
    size: Dp = 56.dp,
    cornerRadius: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(iconUrl) {
        mutableStateOf(
            if (iconUrl.isNotBlank()) IconCache.memory.get(iconUrl) else null
        )
    }

    LaunchedEffect(iconUrl) {
        if (iconUrl.isBlank() || bitmap != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val diskDir = File(context.cacheDir, "icons").apply { mkdirs() }
                val diskFile = File(diskDir, "${IconCache.keyFor(iconUrl)}.img")
                val bytes = if (diskFile.exists() && diskFile.length() > 0L) {
                    diskFile.readBytes()
                } else {
                    val req = Request.Builder().url(iconUrl).build()
                    IconCache.httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@runCatching null
                        val data = resp.body?.bytes() ?: return@runCatching null
                        diskFile.writeBytes(data)
                        data
                    }
                }
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                decoded?.asImageBitmap()?.also {
                    IconCache.memory.put(iconUrl, it)
                }
            }.getOrNull()
        }
        if (loaded != null) {
            bitmap = loaded
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    val baseColor = remember(accentHex) { parseAccentColor(accentHex) }
    val endColor = remember(baseColor) {
        Color(
            red = (baseColor.red * 0.72f).coerceIn(0f, 1f),
            green = (baseColor.green * 0.78f).coerceIn(0f, 1f),
            blue = (baseColor.blue * 1.12f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }
    val glyph = remember(name) {
        name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "K"
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(baseColor, endColor))),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = glyph,
                color = Color.White,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun parseAccentColor(hex: String): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex.trim()))
    }.getOrElse {
        Color(0xFF2563EB)
    }
}
