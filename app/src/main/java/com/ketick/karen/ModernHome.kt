package com.ketick.karen

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Home untuk tema NOTHING dan iOS:
 * widget di atas, grid app pin, carian, dock (4 pin pertama).
 */
@Composable
fun ModernHome(byKey: Map<String, AppEntry>, onDrawer: () -> Unit, onSettings: () -> Unit) {
    val ios = Store.theme == ThemeMode.IOS
    val pinned = Store.pinned.mapNotNull { byKey[it] }
    val dock = pinned.take(4)
    val grid = pinned.drop(4)

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (ios) {
                IosWeatherTile(Modifier.weight(1f))
                IosBatteryTile(Modifier.weight(1f))
            } else {
                NothingClockTile(Modifier.weight(1f))
                NothingStatusTile(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(20.dp))
        if (pinned.isEmpty()) {
            Text(
                "Tekan lama app dalam drawer > PIN KE HOME.\n4 pin pertama masuk dock.",
                style = hud(12.sp, K.Dim),
            )
        }
        IconGrid(grid)
        Spacer(Modifier.weight(1f))
        if (Store.navMode == NavMode.BUTTON) {
            NavFooter(onDrawer, onSettings)
        } else {
            SearchPill(onDrawer)
        }
        Spacer(Modifier.height(12.dp))
        if (dock.isNotEmpty()) Dock(dock)
    }
}

// ---------- Masa & cuaca ----------

@Composable
private fun rememberNow(): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }
    return now
}

@Composable
private fun rememberWeather(): Wx? {
    var wx by remember { mutableStateOf<Wx?>(null) }
    LaunchedEffect(Store.lat, Store.lon) {
        while (true) {
            fetchWeather(Store.lat, Store.lon)?.let { wx = it }
            delay(30 * 60 * 1000L)
        }
    }
    return wx
}

private val MS = Locale.forLanguageTag("ms-MY")

// ---------- Kad widget ----------

@Composable
private fun Tile(modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    val ios = Store.theme == ThemeMode.IOS
    val shape = RoundedCornerShape(if (ios) 22.dp else 28.dp)
    val base = modifier.aspectRatio(1f).clip(shape)
    val styled = if (ios) {
        base.background(Color.White.copy(alpha = 0.16f))
    } else {
        base.background(Color(0xFF0E0E0E)).border(1.dp, Color(0xFF242424), shape)
    }
    Box(styled.padding(14.dp), content = content)
}

/** Jam dot-matrix dua baris (jam / minit), titik merah gaya Nothing. */
@Composable
private fun NothingClockTile(modifier: Modifier) {
    val ctx = LocalContext.current
    val now = rememberNow()
    val h = now.format(DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(ctx)) "HH" else "hh"))
    val m = now.format(DateTimeFormatter.ofPattern("mm"))
    Tile(modifier) {
        Box(Modifier.align(Alignment.TopEnd).size(8.dp).clip(CircleShape).background(K.Red))
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints {
                val cell = minOf(maxWidth / dotCols("00"), 11.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    DotMatrixText(h, cell, off = Color(0xFF1A1A1A)) { _, _ -> Color.White }
                    Spacer(Modifier.height(cell))
                    DotMatrixText(m, cell, off = Color(0xFF1A1A1A)) { _, _ -> Color.White }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(now.format(DateTimeFormatter.ofPattern("EEE, d MMM", MS)), style = hud(11.sp, K.Dim))
        }
    }
}

@Composable
private fun NothingStatusTile(modifier: Modifier) {
    val battery by rememberBattery()
    val (pct, charging) = battery
    val wx = rememberWeather()
    Tile(modifier) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            BatteryRing(pct, charging, ringSize = 92.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                wx?.let { "${it.temp}° ${wxLabel(it.code).lowercase()}" } ?: "...",
                style = hud(12.sp, Color.White),
                maxLines = 1,
            )
            Text(Store.place.lowercase(), style = hud(10.sp, K.Dim))
        }
    }
}

@Composable
private fun IosWeatherTile(modifier: Modifier) {
    val wx = rememberWeather()
    Tile(modifier) {
        Column(Modifier.fillMaxSize()) {
            Text(Store.place, style = hud(15.sp, Color.White, FontWeight.SemiBold), maxLines = 1)
            Text(
                wx?.let { "${it.temp}°" } ?: "--°",
                style = hud(46.sp, Color.White, FontWeight.Light),
            )
            Spacer(Modifier.weight(1f))
            Text(
                wx?.let { wxLabel(it.code).lowercase().replaceFirstChar { c -> c.uppercase() } } ?: "Memuat…",
                style = hud(13.sp, Color.White, FontWeight.Medium),
            )
        }
    }
}

@Composable
private fun IosBatteryTile(modifier: Modifier) {
    val battery by rememberBattery()
    val (pct, charging) = battery
    val now = rememberNow()
    val green = Color(0xFF30D158)
    val col = if (pct <= 20 && !charging) Color(0xFFFF453A) else green
    Tile(modifier) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val sw = 9.dp.toPx()
                    val inset = sw / 2
                    val arcSize = Size(size.width - sw, size.height - sw)
                    drawArc(Color.White.copy(alpha = 0.18f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(sw))
                    drawArc(col, -90f, 360f * pct / 100f, false, Offset(inset, inset), arcSize, style = Stroke(sw, cap = StrokeCap.Round))
                }
                Text(
                    (if (charging) "⚡" else "") + "$pct%",
                    style = hud(20.sp, Color.White, FontWeight.SemiBold),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMM", MS)), style = hud(12.sp, Color.White), maxLines = 1)
        }
    }
}

// ---------- Grid, carian, dock ----------

@Composable
private fun IconGrid(apps: List<AppEntry>, cols: Int = 4) {
    apps.chunked(cols).forEach { row ->
        Row(Modifier.fillMaxWidth()) {
            row.forEach { AppCell(it, Modifier.weight(1f), showLabel = true) }
            repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun AppCell(app: AppEntry, modifier: Modifier, showLabel: Boolean) {
    val ctx = LocalContext.current
    val ios = Store.theme == ThemeMode.IOS
    AppTile(app, { Apps.launch(ctx, it.key) }, modifier) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (Store.showIcons) {
                AppIcon(app, 56.dp)
            } else {
                Box(
                    Modifier.size(56.dp).clip(iconShape()).background(Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) { Text(app.label.take(1), style = hud(20.sp, Color.White)) }
            }
            if (showLabel) {
                Spacer(Modifier.height(5.dp))
                Text(
                    app.label.disp(),
                    style = hud(11.sp, Color.White).copy(
                        shadow = if (ios) Shadow(Color.Black.copy(alpha = 0.5f), blurRadius = 6f) else null,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchPill(onClick: () -> Unit) {
    val ios = Store.theme == ThemeMode.IOS
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val base = Modifier.clip(CircleShape)
        val styled = if (ios) {
            base.background(Color.White.copy(alpha = 0.2f))
        } else {
            base.background(Color(0xFF0E0E0E)).border(1.dp, Color(0xFF2A2A2A), CircleShape)
        }
        Row(
            styled.clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!ios) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(K.Red))
                Spacer(Modifier.width(8.dp))
            }
            Text(if (ios) "⌕  Cari" else "cari", style = hud(13.sp, Color.White))
        }
    }
}

@Composable
private fun Dock(apps: List<AppEntry>) {
    val ios = Store.theme == ThemeMode.IOS
    val shape = RoundedCornerShape(30.dp)
    val bg = if (ios) {
        Modifier.clip(shape).background(Color.White.copy(alpha = 0.18f))
    } else {
        Modifier
    }
    Row(bg.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        apps.forEach { AppCell(it, Modifier.weight(1f), showLabel = false) }
        repeat(4 - apps.size) { Spacer(Modifier.weight(1f)) }
    }
}
