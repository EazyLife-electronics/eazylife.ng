package ng.eazylife.app

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/* Shared schematic symbols, plotting and animation helpers for the lesson simulations. */

// =============================================================== shared helpers

internal val Live = Color(0xFFF59E0B)
internal val Grey = Color(0xFFB8C4C1)
internal val Red = Color(0xFFDC2626)
internal val Blue = Color(0xFF2563EB)
internal val PartInk = Color(0xFF1A2E2B)

internal fun rsig(v: Double, d: Int = 2): Double = BigDecimal(v).round(MathContext(d)).toDouble()
internal fun logVal(x: Float): Double = rsig(10.0.pow(x.toDouble()))
internal fun fmtF(c: Double): String = when {
    c >= 1e-3 -> sig(c * 1e3) + " mF"
    c >= 1e-6 -> sig(c * 1e6) + " µF"
    c >= 1e-9 -> sig(c * 1e9) + " nF"
    else -> sig(c * 1e12) + " pF"
}
internal fun fmtH(l: Double): String = if (l >= 1.0) sig(l) + " H" else sig(l * 1e3) + " mH"
internal fun fmtT(t: Double): String = when {
    t >= 1.0 -> sig(t) + " s"
    t >= 1e-3 -> sig(t * 1e3) + " ms"
    else -> sig(t * 1e6) + " µs"
}
internal fun fmtHz(f: Double): String = when {
    f >= 1e6 -> sig(f / 1e6) + " MHz"
    f >= 1e3 -> sig(f / 1e3) + " kHz"
    else -> sig(f) + " Hz"
}
internal fun volts(v: Double) = sig(v, 3) + " V"

internal class SchClock { var t by mutableStateOf(0f) }

@Composable
internal fun rememberSchClock(): SchClock {
    val c = remember { SchClock() }
    LaunchedEffect(Unit) {
        var start = 0L
        while (true) withFrameNanos { now ->
            if (start == 0L) start = now
            c.t = (now - start) / 1_000_000_000f
        }
    }
    return c
}

internal class Player { var u by mutableStateOf(0f); var playing by mutableStateOf(false) }

@Composable
internal fun rememberPlayer(durationSec: Float): Player {
    val p = remember { Player() }
    val dur by rememberUpdatedState(durationSec)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { now ->
            if (last != 0L && p.playing) {
                p.u += (now - last) / 1_000_000_000f / dur
                if (p.u >= 1f) { p.u = 1f; p.playing = false }
            }
            last = now
        }
    }
    return p
}

@Composable
internal fun SchCanvas(aspect: Float, draw: DrawScope.(Float, Float) -> Unit) {
    val clock = rememberSchClock()
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(aspect)) { this.draw(size.width / 620f, clock.t) }
}

@Composable
internal fun SchSlider(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, step: Float, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Brand.ink, fontSize = 13.sp)
            Text(valueText, color = Brand.teal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = value, onValueChange = { onChange((it / step).roundToInt() * step) }, valueRange = range)
    }
}

@Composable
internal fun SchChips(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        options.forEachIndexed { i, o -> FilterChip(selected = selected == i, onClick = { onSelect(i) }, label = { Text(o, fontSize = 11.sp) }) }
    }
}

@Composable
internal fun SchTiles(vararg items: Pair<String, String>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (a, b) -> ResultTile(a, b, Modifier.weight(1f)) }
    }
}

internal fun DrawScope.lbl(text: String, x: Float, y: Float, px: Float, color: Color = ToolMuted, align: Paint.Align = Paint.Align.CENTER) {
    val paint = Paint().apply {
        isAntiAlias = true; textAlign = align; textSize = px; this.color = color.toArgb(); typeface = Typeface.DEFAULT_BOLD
    }
    drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
}

/** Wire through unscaled points (x1,y1,x2,y2,...). */
internal fun DrawScope.wire(s: Float, color: Color, vararg xy: Float) {
    val path = Path().apply {
        moveTo(xy[0] * s, xy[1] * s)
        var i = 2
        while (i < xy.size) { lineTo(xy[i] * s, xy[i + 1] * s); i += 2 }
    }
    drawPath(path, color, style = Stroke(3.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

internal fun DrawScope.flow(s: Float, phase: Float, color: Color, vararg xy: Float) {
    val pts = (0 until xy.size / 2).map { Offset(xy[it * 2] * s, xy[it * 2 + 1] * s) }
    if (pts.size < 2) return
    val lens = (0 until pts.size - 1).map { (pts[it + 1] - pts[it]).getDistance() }
    val total = lens.sum()
    if (total <= 0f) return
    val n = max(2, (total / (30f * s)).toInt())
    for (i in 0 until n) {
        var d = ((i.toFloat() / n + phase) % 1f) * total
        var seg = 0
        while (seg < lens.size - 1 && d > lens[seg]) { d -= lens[seg]; seg++ }
        val t = if (lens[seg] > 0f) d / lens[seg] else 0f
        drawCircle(color, 4.2f * s, pts[seg] + (pts[seg + 1] - pts[seg]) * t)
    }
}

internal fun DrawScope.l(s: Float, c: Color, x1: Float, y1: Float, x2: Float, y2: Float, w: Float = 3f) =
    drawLine(c, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s), strokeWidth = w * s, cap = StrokeCap.Round)

// ---------------------------------------------------------------- schematic symbols
// Each symbol is drawn horizontally around (cx, cy); wrap in rotate() for vertical use.

internal fun DrawScope.symResistor(s: Float, cx: Float, cy: Float, half: Float = 40f, c: Color = PartInk) {
    val body = half - 14f
    l(s, c, cx - half, cy, cx - body, cy); l(s, c, cx + body, cy, cx + half, cy)
    val path = Path().apply {
        moveTo((cx - body) * s, cy * s)
        val ys = listOf(-9f, 9f, -9f, 9f, -9f, 0f)
        ys.forEachIndexed { i, dy -> lineTo((cx - body + (i + 1) * (2f * body / 6f)) * s, (cy + dy) * s) }
    }
    drawPath(path, c, style = Stroke(3f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

internal fun DrawScope.symCapacitor(s: Float, cx: Float, cy: Float, polar: Boolean = false, c: Color = PartInk) {
    l(s, c, cx - 40f, cy, cx - 5f, cy); l(s, c, cx + 5f, cy, cx + 40f, cy)
    l(s, c, cx - 5f, cy - 18f, cx - 5f, cy + 18f, 4f)
    if (polar) {
        val p = Path().apply { moveTo((cx + 11f) * s, (cy - 18f) * s); quadraticBezierTo((cx + 3f) * s, cy * s, (cx + 11f) * s, (cy + 18f) * s) }
        drawPath(p, c, style = Stroke(4f * s, cap = StrokeCap.Round))
        lbl("+", (cx - 14f) * s, (cy - 12f) * s, 13f * s, c)
    } else l(s, c, cx + 5f, cy - 18f, cx + 5f, cy + 18f, 4f)
}

internal fun DrawScope.symInductor(s: Float, cx: Float, cy: Float, c: Color = PartInk) {
    l(s, c, cx - 40f, cy, cx - 30f, cy); l(s, c, cx + 30f, cy, cx + 40f, cy)
    for (i in 0 until 4) {
        drawArc(c, 180f, 180f, false, Offset((cx - 30f + i * 15f) * s, (cy - 7.5f) * s), Size(15f * s, 15f * s), style = Stroke(3f * s, cap = StrokeCap.Round))
    }
}

internal fun DrawScope.symDiode(s: Float, cx: Float, cy: Float, half: Float = 40f, c: Color = PartInk) {
    l(s, c, cx - half, cy, cx - 10f, cy); l(s, c, cx + 10f, cy, cx + half, cy)
    val tri = Path().apply {
        moveTo((cx - 10f) * s, (cy - 14f) * s); lineTo((cx - 10f) * s, (cy + 14f) * s); lineTo((cx + 10f) * s, cy * s); close()
    }
    drawPath(tri, Color.White); drawPath(tri, c, style = Stroke(3f * s, join = StrokeJoin.Round))
    l(s, c, cx + 10f, cy - 14f, cx + 10f, cy + 14f, 3.5f)
}

internal fun DrawScope.symBattery(s: Float, cx: Float, cy: Float) {
    l(s, PartInk, cx, cy - 27f, cx, cy - 10f); l(s, PartInk, cx, cy + 10f, cx, cy + 27f)
    l(s, PartInk, cx - 18f, cy - 10f, cx + 18f, cy - 10f, 5f)
    l(s, PartInk, cx - 10f, cy + 10f, cx + 10f, cy + 10f, 5f)
    lbl("+", (cx + 30f) * s, (cy - 6f) * s, 14f * s, PartInk)
    lbl("−", (cx + 30f) * s, (cy + 16f) * s, 14f * s, PartInk)
}

internal fun DrawScope.symSwitch(s: Float, cx: Float, cy: Float, closed: Boolean) {
    drawCircle(PartInk, 4f * s, Offset((cx - 30f) * s, cy * s)); drawCircle(PartInk, 4f * s, Offset((cx + 30f) * s, cy * s))
    if (closed) l(s, PartInk, cx - 30f, cy, cx + 30f, cy, 3.5f) else l(s, PartInk, cx - 30f, cy, cx + 22f, cy - 22f, 3.5f)
}

internal fun DrawScope.symGround(s: Float, x: Float, y: Float) {
    l(s, PartInk, x, y, x, y + 8f)
    l(s, PartInk, x - 14f, y + 8f, x + 14f, y + 8f); l(s, PartInk, x - 9f, y + 14f, x + 9f, y + 14f); l(s, PartInk, x - 4f, y + 20f, x + 4f, y + 20f)
}

internal fun DrawScope.symSource(s: Float, cx: Float, cy: Float, text: String, ac: Boolean = false) {
    drawCircle(Color.White, 18f * s, Offset(cx * s, cy * s)); drawCircle(PartInk, 18f * s, Offset(cx * s, cy * s), style = Stroke(3f * s))
    if (ac) {
        val p = Path().apply {
            moveTo((cx - 10f) * s, cy * s)
            for (i in 0..20) lineTo((cx - 10f + i) * s, (cy - 7f * sin(i / 20f * 2f * PI.toFloat())) * s)
        }
        drawPath(p, PartInk, style = Stroke(2.5f * s))
    } else lbl(text, cx * s, (cy + 5f) * s, 12f * s, PartInk)
}

internal fun DrawScope.symMeter(s: Float, cx: Float, cy: Float, letter: String) {
    drawCircle(Color.White, 17f * s, Offset(cx * s, cy * s)); drawCircle(PartInk, 17f * s, Offset(cx * s, cy * s), style = Stroke(3f * s))
    lbl(letter, cx * s, (cy + 5f) * s, 14f * s, PartInk)
}

internal fun DrawScope.symLamp(s: Float, cx: Float, cy: Float, glow: Float) {
    if (glow > 0.02f) for (i in 3 downTo 1) drawCircle(Color(0xFFFACC15).copy(alpha = glow * 0.14f), (14f + i * 9f) * s, Offset(cx * s, cy * s))
    drawCircle(Color(0xFFFACC15).copy(alpha = 0.2f + 0.8f * glow), 15f * s, Offset(cx * s, cy * s))
    drawCircle(PartInk, 15f * s, Offset(cx * s, cy * s), style = Stroke(3f * s))
    l(s, PartInk, cx - 10.6f, cy - 10.6f, cx + 10.6f, cy + 10.6f, 2.5f); l(s, PartInk, cx + 10.6f, cy - 10.6f, cx - 10.6f, cy + 10.6f, 2.5f)
}

internal fun DrawScope.symMotor(s: Float, cx: Float, cy: Float) {
    drawCircle(Color.White, 16f * s, Offset(cx * s, cy * s)); drawCircle(PartInk, 16f * s, Offset(cx * s, cy * s), style = Stroke(3f * s))
    lbl("M", cx * s, (cy + 6f) * s, 16f * s, PartInk)
}

/** NPN transistor centred at (cx, cy). Base lead to the left at cx-45; collector up-right, emitter down-right. */
internal fun DrawScope.symNpn(s: Float, cx: Float, cy: Float, on: Boolean) {
    val c = PartInk
    drawCircle(if (on) Color(0xFFFEF3C7) else Color.White, 34f * s, Offset((cx + 6f) * s, cy * s))
    drawCircle(c, 34f * s, Offset((cx + 6f) * s, cy * s), style = Stroke(2.5f * s))
    l(s, c, cx - 45f, cy, cx, cy); l(s, c, cx, cy - 20f, cx, cy + 20f, 4f)
    wire(s, c, cx, cy - 9f, cx + 22f, cy - 26f, cx + 22f, cy - 50f)
    wire(s, c, cx, cy + 9f, cx + 22f, cy + 26f, cx + 22f, cy + 50f)
    val arrow = Path().apply {
        moveTo((cx + 22f) * s, (cy + 26f) * s); lineTo((cx + 11f) * s, (cy + 24f) * s); lineTo((cx + 18f) * s, (cy + 14f) * s); close()
    }
    drawPath(arrow, c)
}

internal fun DrawScope.symOpAmp(s: Float, cx: Float, cy: Float, plusOnTop: Boolean) {
    val tri = Path().apply { moveTo((cx - 40f) * s, (cy - 44f) * s); lineTo((cx - 40f) * s, (cy + 44f) * s); lineTo((cx + 46f) * s, cy * s); close() }
    drawPath(tri, Color.White); drawPath(tri, PartInk, style = Stroke(3f * s, join = StrokeJoin.Round))
    val top = if (plusOnTop) "+" else "−"
    val bottom = if (plusOnTop) "−" else "+"
    lbl(top, (cx - 28f) * s, (cy - 17f) * s, 16f * s, PartInk)
    lbl(bottom, (cx - 28f) * s, (cy + 29f) * s, 16f * s, PartInk)
}

internal fun DrawScope.symBlock(s: Float, x: Float, y: Float, w: Float, h: Float, title: String) {
    drawRoundRect(Color(0xFFDDF1EA), Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(8f * s))
    drawRoundRect(PartInk, Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(8f * s), style = Stroke(3f * s))
    lbl(title, (x + w / 2f) * s, (y + h / 2f + 6f) * s, 17f * s, PartInk)
}

// ---------------------------------------------------------------- plot helpers

internal fun DrawScope.plotBox(s: Float, x: Float, y: Float, w: Float, h: Float) {
    drawRoundRect(Color(0xFFF1F7F5), Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(8f * s))
    for (i in 1..3) l(s, Color(0xFFDCE8E4), x, y + h * i / 4f, x + w, y + h * i / 4f, 1.5f)
    l(s, Grey, x, y + h, x + w, y + h, 2f); l(s, Grey, x, y, x, y + h, 2f)
}

/** fn maps u in [0,1] to a normalised value (0 = bottom, 1 = top). */
internal fun DrawScope.plotCurve(s: Float, x: Float, y: Float, w: Float, h: Float, color: Color, width: Float = 3.5f, fn: (Float) -> Float) {
    val p = Path()
    val n = 140
    for (i in 0..n) {
        val u = i.toFloat() / n
        val v = fn(u).coerceIn(-0.04f, 1.04f)
        val px = (x + u * w) * s
        val py = (y + h - v * h) * s
        if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
    }
    drawPath(p, color, style = Stroke(width * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

internal fun DrawScope.dashed(s: Float, c: Color, x1: Float, y1: Float, x2: Float, y2: Float) =
    drawLine(c, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s), strokeWidth = 2f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f * s, 6f * s)))

