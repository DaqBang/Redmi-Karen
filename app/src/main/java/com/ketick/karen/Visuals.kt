package com.ketick.karen

import android.content.ComponentName
import android.content.Context
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// ---------- Wallpaper ----------

object Wall {
    private fun file(ctx: Context) = File(ctx.filesDir, "wallpaper.img")

    /** Salin gambar pilihan ke storan dalaman app. */
    suspend fun import(ctx: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val input = ctx.contentResolver.openInputStream(uri) ?: error("no stream")
            input.use { inp -> file(ctx).outputStream().use { inp.copyTo(it) } }
            true
        }.getOrDefault(false)
    }

    /** Nyahkod dengan saiz dikecilkan ikut skrin. ImageDecoder ikut orientasi EXIF. */
    suspend fun load(ctx: Context): ImageBitmap? = withContext(Dispatchers.IO) {
        val f = file(ctx)
        if (!f.exists()) {
            null
        } else {
            runCatching {
                val dm = ctx.resources.displayMetrics
                val maxW = dm.widthPixels
                val maxH = dm.heightPixels
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(f)) { dec, info, _ ->
                    var sample = 1
                    while (info.size.width / (sample * 2) >= maxW && info.size.height / (sample * 2) >= maxH) {
                        sample *= 2
                    }
                    dec.setTargetSampleSize(sample)
                    dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }.asImageBitmap()
            }.getOrNull()
        }
    }
}

@Composable
fun WallpaperLayer() {
    val ctx = LocalContext.current
    when (Store.wallMode) {
        WallMode.BLACK -> Box(
            Modifier.fillMaxSize().background(
                if (Store.theme == ThemeMode.IOS) {
                    Brush.linearGradient(listOf(Color(0xFF1C1F5E), Color(0xFF5B2A86), Color(0xFFE0607E)))
                } else {
                    SolidColor(K.Black)
                },
            ),
        )
        WallMode.SYSTEM -> Unit // window tunjuk wallpaper sistem di belakang
        WallMode.CUSTOM -> {
            val bmp by produceState<ImageBitmap?>(null, Store.wallVersion) { value = Wall.load(ctx) }
            Box(Modifier.fillMaxSize().background(K.Black))
            bmp?.let {
                Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
    }
    if (Store.wallMode != WallMode.BLACK && Store.wallDim > 0) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = Store.wallDim / 100f)))
    }
}

/** Latar overlay (drawer/CFG): lut sinar sedikit bila ada wallpaper. */
fun overlayBg(): Color = when {
    Store.theme == ThemeMode.IOS -> Color.Black.copy(alpha = if (Store.wallMode == WallMode.SYSTEM) 0.6f else 0.35f)
    Store.wallMode == WallMode.BLACK -> K.Black
    else -> K.Black.copy(alpha = 0.86f)
}

// ---------- Ikon app ----------

object AppIcons {
    private val cache = LruCache<String, ImageBitmap>(220)

    fun cached(key: String): ImageBitmap? = cache.get(key)

    fun load(ctx: Context, app: AppEntry, px: Int): ImageBitmap? {
        cache.get(app.key)?.let { return it }
        return runCatching {
            val d = ctx.packageManager.getActivityIcon(ComponentName(app.pkg, app.cls))
            d.toBitmap(px, px).asImageBitmap()
        }.getOrNull()?.also { cache.put(app.key, it) }
    }
}

fun iconShape(): Shape = when (Store.theme) {
    ThemeMode.KAREN -> RectangleShape
    ThemeMode.NOTHING -> CircleShape
    ThemeMode.IOS -> RoundedCornerShape(percent = 23)
}

private val monoFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
fun AppIcon(app: AppEntry, size: Dp) {
    val ctx = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val bmp by produceState(AppIcons.cached(app.key), app.key) {
        if (value == null) value = withContext(Dispatchers.IO) { AppIcons.load(ctx, app, px) }
    }
    val b = bmp
    if (b == null) {
        Box(Modifier.size(size))
    } else {
        Image(
            bitmap = b,
            contentDescription = null,
            modifier = Modifier.size(size).clip(iconShape()),
            colorFilter = if (Store.monoIcons) monoFilter else null,
        )
    }
}
