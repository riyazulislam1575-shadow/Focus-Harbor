package com.focusharbor.ui.components

import android.content.pm.PackageManager
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.focusharbor.ui.theme.FocusHarborTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object AppIconMemoryCache {
    private val cache = LruCache<String, ImageBitmap>(64)

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }
}

/**
 * Shared app-icon composable backed by the device's own [PackageManager.getApplicationIcon] (D-124).
 * Reused across Reels & Shorts, App Blocker rows, Focus Profile pickers, and Safety List.
 * Renders a clipped rounded square and falls back cleanly to a coloured abbreviation if loading fails.
 */
@Composable
fun AppIcon(
    packageName: String?,
    size: Dp = 38.dp,
    cornerRadius: Dp = 11.dp,
    fallbackAbbr: String = "",
    fallbackColorArgb: Long = 0xFF344139L,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sizePx = with(density) { size.roundToPx().coerceAtLeast(1) }
    val cacheKey = if (!packageName.isNullOrBlank()) "$packageName@$sizePx" else null
    val cachedBitmap = cacheKey?.let { AppIconMemoryCache.get(it) }

    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = cachedBitmap,
        key1 = packageName,
        key2 = sizePx,
    ) {
        if (packageName.isNullOrBlank()) {
            value = null
            return@produceState
        }
        val key = "$packageName@$sizePx"
        val existing = AppIconMemoryCache.get(key)
        if (existing != null) {
            value = existing
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) {
            loadAppIconBitmap(
                packageManager = context.packageManager,
                packageName = packageName,
                targetSizePx = sizePx,
            )
        }
        if (loaded != null) {
            AppIconMemoryCache.put(key, loaded)
        }
        value = loaded
    }

    val shape = RoundedCornerShape(cornerRadius)
    val loadedBitmap = iconBitmap
    if (loadedBitmap != null) {
        Image(
            bitmap = loadedBitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape),
        )
    } else {
        val typography = FocusHarborTheme.typography
        val abbr = fallbackAbbr.ifBlank {
            packageName.orEmpty()
                .substringAfterLast('.')
                .take(2)
                .uppercase()
        }
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(Color(fallbackColorArgb)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = abbr,
                style = typography.btn.copy(
                    fontFamily = typography.numericFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = Color.White,
            )
        }
    }
}

private fun loadAppIconBitmap(
    packageManager: PackageManager,
    packageName: String,
    targetSizePx: Int,
): ImageBitmap? = runCatching {
    val drawable = packageManager.getApplicationIcon(packageName)
    drawable.toBitmap(width = targetSizePx, height = targetSizePx).asImageBitmap()
}.getOrNull()
