package com.ketick.karen

import android.text.format.DateFormat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private data class CornerDrag(val corner: Corner, val origin: Offset, val dist: Float, val armed: Boolean)

private fun cornerAt(p: Offset, w: Float, h: Float, zone: Float): Corner? {
    val left = p.x < zone
    val right = p.x > w - zone
    val top = p.y < zone
    val bottom = p.y > h - zone
    return when {
        top && left -> Corner.TL
        top && right -> Corner.TR
        bottom && left -> Corner.BL
        bottom && right -> Corner.BR
        else -> null
    }
}

private fun cornerOrigin(c: Corner, w: Float, h: Float) = when (c) {
    Corner.TL -> Offset(0f, 0f)
    Corner.TR -> Offset(w, 0f)
    Corner.BL -> Offset(0f, h)
    Corner.BR -> Offset(w, h)
}

private fun Corner.alignment(): Alignment = when (this) {
    Corner.TL -> Alignment.TopStart
    Corner.TR -> Alignment.TopEnd
    Corner.BL -> Alignment.BottomStart
    Corner.BR -> Alignment.BottomEnd
}

private val ZONE = 84.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(apps: List<AppEntry>, active: Boolean, onDrawer: () -> Unit, onSettings: () -> Unit) {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val zonePx = with(density) { ZONE.toPx() }
    val firePx = with(density) { 120.dp.toPx() }
    val swipePx = with(density) { 80.dp.toPx() }
    val onDrawerU by rememberUpdatedState(onDrawer)
    val onSettingsU by rememberUpdatedState(onSettings)
    val activeU by rememberUpdatedState(active)
    val byKey = remember(apps) { apps.associateBy { it.key } }
    var drag by remember { mutableStateOf<CornerDrag?>(null) }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!activeU) return@awaitEachGesture
                    val start = down.position
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    // Bucu hanya aktif jika ada app ditetapkan.
                    val corner = cornerAt(start, w, h, zonePx)?.takeIf { Store.corners[it] != null }
                    var pos = start
                    var armed = false
                    var consumed = false
                    var upTime = down.uptimeMillis
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        pos = ch.position
                        upTime = ch.uptimeMillis
                        if (ch.isConsumed) consumed = true
                        if (corner != null) {
                            val dist = (pos - start).getDistance()
                            val nowArmed = dist > firePx
                            if (nowArmed && !armed && Store.haptics) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            armed = nowArmed
                            if (dist > viewConfiguration.touchSlop) {
                                drag = CornerDrag(corner, cornerOrigin(corner, w, h), dist, armed)
                            }
                        }
                        if (!ch.pressed) break
                    }
                    drag = null
                    val d = pos - start
                    val still = d.getDistance() < viewConfiguration.touchSlop
                    if (!consumed && corner == null && still && upTime - down.uptimeMillis > 550) {
                        // Tekan lama ruang kosong = CFG
                        if (Store.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSettingsU()
                    } else if (corner != null && armed) {
                        Store.corners[corner]?.let { Apps.launch(ctx, it) }
                    } else if (Store.navMode == NavMode.GESTURE) {
                        if (abs(d.y) > swipePx && abs(d.y) > abs(d.x) * 1.4f) {
                            if (d.y < 0) onDrawerU()
                            else if (Store.pullNotif) Apps.expandNotifications(ctx)
                        } else if (Store.drawerAnim == DrawerAnim.HORIZONTAL &&
                            d.x < -swipePx && abs(d.x) > abs(d.y) * 1.4f
                        ) {
                            onDrawerU()
                        }
                    }
                }
            },
    ) {
        // Halang gestur "back" sistem di bucu supaya gestur bucu kita sampai.
        Corner.entries.forEach { c ->
            Box(Modifier.align(c.alignment()).size(ZONE).systemGestureExclusion())
        }

        if (Store.theme != ThemeMode.KAREN) {
            ModernHome(byKey, onDrawer, onSettings)
        } else Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 22.dp, vertical = 16.dp),
        ) {
            Header(onSettings)
            Spacer(Modifier.height(40.dp))
            Clock()
            Spacer(Modifier.height(30.dp))
            StatusBlock(appCount = apps.size)
            Spacer(Modifier.weight(1f))
            Pinned(byKey)
            Spacer(Modifier.height(14.dp))
            NavFooter(onDrawer, onSettings)
        }

        drag?.let { dr ->
            val target = Store.corners[dr.corner]?.let { byKey[it]?.label?.disp() } ?: "?"
            val col = if (dr.armed) K.Red else K.Blue
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(col.copy(alpha = 0.10f), radius = dr.dist, center = dr.origin)
                drawCircle(col, radius = dr.dist, center = dr.origin, style = Stroke(2.dp.toPx()))
                drawCircle(
                    K.White.copy(alpha = 0.5f),
                    radius = firePx,
                    center = dr.origin,
                    style = Stroke(
                        1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
                    ),
                )
            }
            Text(
                text = (if (dr.armed) "LEPAS > " else "TARIK > ") + target,
                style = hud(16.sp, col, FontWeight.Bold),
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
internal fun NavFooter(onDrawer: () -> Unit, onSettings: () -> Unit) {
    val ctx = LocalContext.current
    if (Store.navMode == NavMode.BUTTON) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            NavButton("▲ APP", onDrawer)
            NavButton("▼ NOTIF") { Apps.expandNotifications(ctx) }
            NavButton("⚙ CFG", onSettings)
        }
    } else {
        val side = if (Store.drawerAnim == DrawerAnim.HORIZONTAL) "◀ KIRI / ▲ ATAS: APP" else "▲ SWIPE ATAS: APP"
        Text(
            "$side   ◤◥◣◢ TARIK BUCU",
            style = hud(10.sp, K.Dim),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun NavButton(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = hud(13.sp, K.White),
        modifier = Modifier
            .border(1.dp, K.Blue.copy(alpha = 0.7f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

@Composable
private fun Header(onSettings: () -> Unit) {
    val t = rememberInfiniteTransition(label = "cursor")
    val a by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(550), RepeatMode.Reverse), label = "a",
    )
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("K.A.R.E.N", style = hud(13.sp, K.Red, FontWeight.Bold))
        Text(
            "_",
            style = hud(13.sp, K.Red, FontWeight.Bold),
            modifier = Modifier.graphicsLayer { alpha = if (a > 0.5f) 1f else 0f },
        )
        Spacer(Modifier.weight(1f))
        Text("SYS:OK", style = hud(11.sp, K.Blue))
        Spacer(Modifier.width(8.dp))
        Text(
            "[CFG]",
            style = hud(12.sp, K.White),
            modifier = Modifier.clickable { onSettings() }.padding(8.dp),
        )
    }
}

@Composable
private fun Clock() {
    val ctx = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }
    val pattern = if (DateFormat.is24HourFormat(ctx)) "HH:mm" else "hh:mm"
    val text = now.format(DateTimeFormatter.ofPattern(pattern))
    val blink = now.second % 2 == 0
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cell = minOf(maxWidth / dotCols(text), 16.dp)
        DotMatrixText(text, cell) { _, ch ->
            if (ch == ':') (if (blink) K.Red else K.Red.copy(alpha = 0.2f)) else K.White
        }
    }
    Spacer(Modifier.height(14.dp))
    Text(
        now.format(DateTimeFormatter.ofPattern("EEE  dd MMM yyyy", Locale.forLanguageTag("ms-MY")))
            .uppercase(),
        style = hud(13.sp, K.Dim),
    )
}

@Composable
private fun StatusBlock(appCount: Int) {
    val battery by rememberBattery()
    val (pct, charging) = battery
    var wx by remember { mutableStateOf<Wx?>(null) }
    LaunchedEffect(Store.lat, Store.lon) {
        while (true) {
            fetchWeather(Store.lat, Store.lon)?.let { wx = it }
            delay(30 * 60 * 1000L)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        BatteryRing(pct, charging)
        Spacer(Modifier.width(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            InfoLine("PWR", "$pct%" + if (charging) " // CAS" else "")
            InfoLine("WX ", wx?.let { "${it.temp}°C ${wxLabel(it.code)}" } ?: "MEMUAT...")
            InfoLine("LOC", Store.place.uppercase())
            InfoLine("APP", "$appCount")
        }
    }
}

@Composable
private fun InfoLine(tag: String, value: String) {
    Row {
        Text(tag, style = hud(12.sp, K.Red))
        Spacer(Modifier.width(10.dp))
        Text(value, style = hud(12.sp, K.White), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Pinned(byKey: Map<String, AppEntry>) {
    val ctx = LocalContext.current
    val items = Store.pinned.mapNotNull { byKey[it] }.take(8)
    if (items.isEmpty()) {
        Text("// TIADA PIN — TEKAN LAMA APP DALAM SENARAI", style = hud(10.sp, K.Dim))
        return
    }
    Text("// PANTAS", style = hud(11.sp, K.Red))
    Spacer(Modifier.height(4.dp))
    items.forEachIndexed { i, app ->
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { Apps.launch(ctx, app.key) },
                    onLongClick = {
                        Store.togglePin(app.key)
                        Apps.toast(ctx, "DINYAHPIN")
                    },
                )
                .padding(vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("%02d".format(i + 1), style = hud(13.sp, K.Blue))
            Spacer(Modifier.width(14.dp))
            Text(
                app.label.disp(),
                style = hud(16.sp, K.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
