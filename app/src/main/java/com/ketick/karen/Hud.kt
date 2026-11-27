package com.ketick.karen

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlin.math.cos
import kotlin.math.sin

/** Palet ikut tema. Getter baca Store.theme, jadi UI auto-tukar. */
object K {
    val Black = Color(0xFF000000)
    val White = Color(0xFFEDEDED)
    val Faint = Color(0xFF1E1E1E)

    /** Aksen utama. */
    val Red: Color
        get() = when (Store.theme) {
            ThemeMode.KAREN -> Color(0xFFFF2A2A)
            ThemeMode.NOTHING -> Color(0xFFD71921)
            ThemeMode.IOS -> Color(0xFF0A84FF)
        }

    /** Aksen kedua. */
    val Blue: Color
        get() = when (Store.theme) {
            ThemeMode.KAREN -> Color(0xFF2F7BFF)
            ThemeMode.NOTHING -> Color(0xFFCFCFCF)
            ThemeMode.IOS -> Color(0xFF64D2FF)
        }

    val Dim: Color
        get() = if (Store.theme == ThemeMode.IOS) Color(0xFFA1A1A6) else Color(0xFF6A6A6A)
}

/** Label app: KAREN huruf besar, tema lain ikut asal. */
fun String.disp(): String = if (Store.theme == ThemeMode.KAREN) uppercase() else this

fun hud(
    size: TextUnit = 14.sp,
    color: Color = K.White,
    weight: FontWeight = FontWeight.Normal,
) = TextStyle(
    fontFamily = if (Store.theme == ThemeMode.IOS) FontFamily.SansSerif else FontFamily.Monospace,
    fontSize = size,
    color = color,
    fontWeight = weight,
    letterSpacing = when (Store.theme) {
        ThemeMode.KAREN -> 1.5.sp
        ThemeMode.NOTHING -> 0.8.sp
        ThemeMode.IOS -> 0.sp
    },
)

@Composable
fun KarenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = K.Red,
            secondary = K.Blue,
            background = K.Black,
            surface = Color(0xFF0A0A0A),
            onBackground = K.White,
            onSurface = K.White,
        ),
        content = content,
    )
}

/** Grid titik + bracket bucu (pilihan). Statik, tak dilukis semula setiap frame. */
@Composable
fun HudBackground(brackets: Boolean = false) {
    Canvas(Modifier.fillMaxSize()) {
        val step = 22.dp.toPx()
        val r = 1.dp.toPx()
        val grid = K.Blue.copy(alpha = 0.10f)
        var y = step / 2
        while (y < size.height) {
            var x = step / 2
            while (x < size.width) {
                drawCircle(grid, r, Offset(x, y))
                x += step
            }
            y += step
        }
        if (!brackets) return@Canvas
        val inset = 10.dp.toPx()
        val len = 26.dp.toPx()
        val sw = 2.dp.toPx()
        val w = size.width
        val h = size.height
        val c = K.Red.copy(alpha = 0.85f)
        // atas kiri
        drawLine(c, Offset(inset, inset), Offset(inset + len, inset), sw)
        drawLine(c, Offset(inset, inset), Offset(inset, inset + len), sw)
        // atas kanan
        drawLine(c, Offset(w - inset, inset), Offset(w - inset - len, inset), sw)
        drawLine(c, Offset(w - inset, inset), Offset(w - inset, inset + len), sw)
        // bawah kiri
        drawLine(c, Offset(inset, h - inset), Offset(inset + len, h - inset), sw)
        drawLine(c, Offset(inset, h - inset), Offset(inset, h - inset - len), sw)
        // bawah kanan
        drawLine(c, Offset(w - inset, h - inset), Offset(w - inset - len, h - inset), sw)
        drawLine(c, Offset(w - inset, h - inset), Offset(w - inset, h - inset - len), sw)
    }
}

/** Garis imbasan biru bergerak atas ke bawah, kemudian rehat sekejap. */
@Composable
fun ScanLine() {
    val t = rememberInfiniteTransition(label = "scan")
    val p by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
        label = "p",
    )
    Canvas(Modifier.fillMaxSize()) {
        val sweep = 0.6f
        if (p > sweep) return@Canvas
        val y = size.height * (p / sweep)
        val tail = 150.dp.toPx()
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.Transparent, K.Blue.copy(alpha = 0.16f)),
                startY = y - tail,
                endY = y,
            ),
            topLeft = Offset(0f, y - tail),
            size = Size(size.width, tail),
        )
        drawLine(K.Blue.copy(alpha = 0.85f), Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx())
    }
}

// ---------- Fon dot-matrix 5x7 (gaya Nothing) ----------

private val GLYPHS: Map<Char, List<String>> = mapOf(
    '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    '2' to listOf("01110", "10001", "00001", "00010", "00100", "01000", "11111"),
    '3' to listOf("11111", "00010", "00100", "00010", "00001", "10001", "01110"),
    '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    '6' to listOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
    '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    '9' to listOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
    ':' to listOf("0", "0", "1", "0", "1", "0", "0"),
    ' ' to listOf("0", "0", "0", "0", "0", "0", "0"),
)

private fun glyph(c: Char) = GLYPHS[c] ?: GLYPHS.getValue(' ')

fun dotCols(text: String): Int =
    text.sumOf { glyph(it)[0].length } + (text.length - 1).coerceAtLeast(0)

@Composable
fun DotMatrixText(
    text: String,
    cell: Dp,
    off: Color = K.Faint,
    colorFor: (index: Int, ch: Char) -> Color,
) {
    val cols = dotCols(text)
    Canvas(Modifier.size(cell * cols, cell * 7)) {
        val c = cell.toPx()
        val r = c * 0.36f
        var x0 = 0
        text.forEachIndexed { i, ch ->
            val g = glyph(ch)
            val w = g[0].length
            val on = colorFor(i, ch)
            for (row in 0 until 7) {
                for (col in 0 until w) {
                    val lit = g[row][col] == '1'
                    drawCircle(
                        color = if (lit) on else off,
                        radius = r,
                        center = Offset((x0 + col) * c + c / 2, row * c + c / 2),
                    )
                }
            }
            x0 += w + 1
        }
    }
}

/** Halang sentuhan daripada tembus ke skrin di bawah (overlay). */
fun Modifier.blockTouches(): Modifier = pointerInput(Unit) {
    awaitEachGesture { awaitFirstDown(requireUnconsumed = false) }
}

// ---------- Bateri ----------

@Composable
fun rememberBattery(): State<Pair<Int, Boolean>> {
    val ctx = LocalContext.current
    val st = remember { mutableStateOf(100 to false) }
    DisposableEffect(Unit) {
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
                st.value = (if (level >= 0) level * 100 / scale else 0) to charging
            }
        }
        ContextCompat.registerReceiver(
            ctx, r, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_EXPORTED,
        )
        onDispose { ctx.unregisterReceiver(r) }
    }
    return st
}

@Composable
fun BatteryRing(pct: Int, charging: Boolean, ringSize: Dp = 96.dp) {
    val color = if (pct <= 20 && !charging) K.Red else K.Blue
    Box(Modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val ticks = 40
            val lit = (pct * ticks + 50) / 100
            val cx = size.width / 2
            val cy = size.height / 2
            val rOut = size.minDimension / 2 - 2.dp.toPx()
            val rIn = rOut - 10.dp.toPx()
            for (i in 0 until ticks) {
                val a = Math.toRadians(-90.0 + i * 360.0 / ticks)
                val cs = cos(a).toFloat()
                val sn = sin(a).toFloat()
                drawLine(
                    color = if (i < lit) color else K.Faint,
                    start = Offset(cx + rIn * cs, cy + rIn * sn),
                    end = Offset(cx + rOut * cs, cy + rOut * sn),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$pct", style = hud(22.sp, K.White, FontWeight.Bold))
            Text(if (charging) "CHG" else "PWR", style = hud(10.sp, color))
        }
    }
}
