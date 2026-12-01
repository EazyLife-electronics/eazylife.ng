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

/*
 * Real circuit schematics (proper component symbols, animated current) and physically
 * correct simulations for the STEM lessons. One composable per lesson topic.
 * LessonVisualLab() is the single entry point used by every native lesson.
 */

@Composable
internal fun LessonVisualLab(module: Int) {
    when (module) {
        6 -> RcSim()
        7 -> RlSim()
        8 -> TransistorSim()
        9 -> OpAmpSim()
        10 -> Timer555Sim()
        else -> GenericLessonLab(module)
    }
}

// =============================================================== shared helpers

private val Live = Color(0xFFF59E0B)
private val Grey = Color(0xFFB8C4C1)
private val Red = Color(0xFFDC2626)
private val Blue = Color(0xFF2563EB)
private val PartInk = Color(0xFF19332F)

private fun rsig(v: Double, d: Int = 2): Double = BigDecimal(v).round(MathContext(d)).toDouble()
private fun logVal(x: Float): Double = rsig(10.0.pow(x.toDouble()))
private fun fmtF(c: Double): String = when {
    c >= 1e-3 -> sig(c * 1e3) + " mF"
    c >= 1e-6 -> sig(c * 1e6) + " µF"
    c >= 1e-9 -> sig(c * 1e9) + " nF"
    else -> sig(c * 1e12) + " pF"
}
private fun fmtH(l: Double): String = if (l >= 1.0) sig(l) + " H" else sig(l * 1e3) + " mH"
private fun fmtT(t: Double): String = when {
    t >= 1.0 -> sig(t) + " s"
    t >= 1e-3 -> sig(t * 1e3) + " ms"
    else -> sig(t * 1e6) + " µs"
}
private fun fmtHz(f: Double): String = when {
    f >= 1e6 -> sig(f / 1e6) + " MHz"
    f >= 1e3 -> sig(f / 1e3) + " kHz"
    else -> sig(f) + " Hz"
}
private fun volts(v: Double) = sig(v, 3) + " V"

private class SchClock { var t by mutableStateOf(0f) }

@Composable
private fun rememberSchClock(): SchClock {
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

private class Player { var u by mutableStateOf(0f); var playing by mutableStateOf(false) }

@Composable
private fun rememberPlayer(durationSec: Float): Player {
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
private fun SchCanvas(aspect: Float, draw: DrawScope.(Float, Float) -> Unit) {
    val clock = rememberSchClock()
    Canvas(Modifier.fillMaxWidth().aspectRatio(aspect)) { this.draw(size.width / 620f, clock.t) }
}

@Composable
private fun SchSlider(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, step: Float, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = ToolInk, fontSize = 13.sp)
            Text(valueText, color = ToolTeal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = value, onValueChange = { onChange((it / step).roundToInt() * step) }, valueRange = range)
    }
}

@Composable
private fun SchChips(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        options.forEachIndexed { i, o -> FilterChip(selected = selected == i, onClick = { onSelect(i) }, label = { Text(o, fontSize = 11.sp) }) }
    }
}

@Composable
private fun SchTiles(vararg items: Pair<String, String>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (a, b) -> ResultTile(a, b, Modifier.weight(1f)) }
    }
}

private fun DrawScope.lbl(text: String, x: Float, y: Float, px: Float, color: Color = ToolMuted, align: Paint.Align = Paint.Align.CENTER) {
    val paint = Paint().apply {
        isAntiAlias = true; textAlign = align; textSize = px; this.color = color.toArgb(); typeface = Typeface.DEFAULT_BOLD
    }
    drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
}

/** Wire through unscaled points (x1,y1,x2,y2,...). */
private fun DrawScope.wire(s: Float, color: Color, vararg xy: Float) {
    val path = Path().apply {
        moveTo(xy[0] * s, xy[1] * s)
        var i = 2
        while (i < xy.size) { lineTo(xy[i] * s, xy[i + 1] * s); i += 2 }
    }
    drawPath(path, color, style = Stroke(3.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.flow(s: Float, phase: Float, color: Color, vararg xy: Float) {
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

private fun DrawScope.l(s: Float, c: Color, x1: Float, y1: Float, x2: Float, y2: Float, w: Float = 3f) =
    drawLine(c, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s), strokeWidth = w * s, cap = StrokeCap.Round)

// ---------------------------------------------------------------- schematic symbols
// Each symbol is drawn horizontally around (cx, cy); wrap in rotate() for vertical use.

private fun DrawScope.symResistor(s: Float, cx: Float, cy: Float, half: Float = 40f, c: Color = PartInk) {
    val body = half - 14f
    l(s, c, cx - half, cy, cx - body, cy); l(s, c, cx + body, cy, cx + half, cy)
    val path = Path().apply {
        moveTo((cx - body) * s, cy * s)
        val ys = listOf(-9f, 9f, -9f, 9f, -9f, 0f)
        ys.forEachIndexed { i, dy -> lineTo((cx - body + (i + 1) * (2f * body / 6f)) * s, (cy + dy) * s) }
    }
    drawPath(path, c, style = Stroke(3f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.symCapacitor(s: Float, cx: Float, cy: Float, polar: Boolean = false, c: Color = PartInk) {
    l(s, c, cx - 40f, cy, cx - 5f, cy); l(s, c, cx + 5f, cy, cx + 40f, cy)
    l(s, c, cx - 5f, cy - 18f, cx - 5f, cy + 18f, 4f)
    if (polar) {
        val p = Path().apply { moveTo((cx + 11f) * s, (cy - 18f) * s); quadraticBezierTo((cx + 3f) * s, cy * s, (cx + 11f) * s, (cy + 18f) * s) }
        drawPath(p, c, style = Stroke(4f * s, cap = StrokeCap.Round))
        lbl("+", (cx - 14f) * s, (cy - 12f) * s, 13f * s, c)
    } else l(s, c, cx + 5f, cy - 18f, cx + 5f, cy + 18f, 4f)
}

private fun DrawScope.symInductor(s: Float, cx: Float, cy: Float, c: Color = PartInk) {
    l(s, c, cx - 40f, cy, cx - 30f, cy); l(s, c, cx + 30f, cy, cx + 40f, cy)
    for (i in 0 until 4) {
        drawArc(c, 180f, 180f, false, Offset((cx - 30f + i * 15f) * s, (cy - 7.5f) * s), Size(15f * s, 15f * s), style = Stroke(3f * s, cap = StrokeCap.Round))
    }
}

private fun DrawScope.symDiode(s: Float, cx: Float, cy: Float, half: Float = 40f, c: Color = PartInk) {
    l(s, c, cx - half, cy, cx - 10f, cy); l(s, c, cx + 10f, cy, cx + half, cy)
    val tri = Path().apply {
        moveTo((cx - 10f) * s, (cy - 14f) * s); lineTo((cx - 10f) * s, (cy + 14f) * s); lineTo((cx + 10f) * s, cy * s); close()
    }
    drawPath(tri, Color.White); drawPath(tri, c, style = Stroke(3f * s, join = StrokeJoin.Round))
    l(s, c, cx + 10f, cy - 14f, cx + 10f, cy + 14f, 3.5f)
}

private fun DrawScope.symBattery(s: Float, cx: Float, cy: Float) {
    l(s, PartInk, cx, cy - 27f, cx, cy - 10f); l(s, PartInk, cx, cy + 10f, cx, cy + 27f)
    l(s, PartInk, cx - 18f, cy - 10f, cx + 18f, cy - 10f, 5f)
    l(s, PartInk, cx - 10f, cy + 10f, cx + 10f, cy + 10f, 5f)
    lbl("+", (cx + 30f) * s, (cy - 6f) * s, 14f * s, PartInk)
    lbl("−", (cx + 30f) * s, (cy + 16f) * s, 14f * s, PartInk)
}

private fun DrawScope.symSwitch(s: Float, cx: Float, cy: Float, closed: Boolean) {
    drawCircle(PartInk, 4f * s, Offset((cx - 30f) * s, cy * s)); drawCircle(PartInk, 4f * s, Offset((cx + 30f) * s, cy * s))
    if (closed) l(s, PartInk, cx - 30f, cy, cx + 30f, cy, 3.5f) else l(s, PartInk, cx - 30f, cy, cx + 22f, cy - 22f, 3.5f)
}

private fun DrawScope.symGround(s: Float, x: Float, y: Float) {
    l(s, PartInk, x, y, x, y + 8f)
    l(s, PartInk, x - 14f, y + 8f, x + 14f, y + 8f); l(s, PartInk, x - 9f, y + 14f, x + 9f, y + 14f); l(s, PartInk, x - 4f, y + 20f, x + 4f, y + 20f)
}

private fun DrawScope.symSource(s: Float, cx: Float, cy: Float, text: String, ac: Boolean = false) {
    drawCircle(Color.White, 18f * s, Offset(cx * s, cy * s)); drawCircle(PartInk, 18f * s, Offset(cx * s, cy * s), style = Stroke(3f * s))
    if (ac) {
        val p = Path().apply {
            moveTo((cx - 10f) * s, cy * s)
            for (i in 0..20) lineTo((cx - 10f + i) * s, (cy - 7f * sin(i / 20f * 2f * PI.toFloat())) * s)
        }
        drawPath(p, PartInk, style = Stroke(2.5f * s))
    } else lbl(text, cx * s, (cy + 5f) * s, 12f * s, PartInk)
}

private fun DrawScope.symMeter(s: Float, cx: Float, cy: Float, letter: String) {
    drawCircle(Color.White, 17f * s, Offset(cx * s, cy * s)); drawCircle(PartInk, 17f * s, Offset(cx * s, cy * s), style = Stroke(3f * s))
    lbl(letter, cx * s, (cy + 5f) * s, 14f * s, PartInk)
}

private fun DrawScope.symLamp(s: Float, cx: Float, cy: Float, glow: Float) {
    if (glow > 0.02f) for (i in 3 downTo 1) drawCircle(Color(0xFFFACC15).copy(alpha = glow * 0.14f), (14f + i * 9f) * s, Offset(cx * s, cy * s))
    drawCircle(Color(0xFFFACC15).copy(alpha = 0.2f + 0.8f * glow), 15f * s, Offset(cx * s, cy * s))
    drawCircle(PartInk, 15f * s, Offset(cx * s, cy * s), style = Stroke(3f * s))
    l(s, PartInk, cx - 10.6f, cy - 10.6f, cx + 10.6f, cy + 10.6f, 2.5f); l(s, PartInk, cx + 10.6f, cy - 10.6f, cx - 10.6f, cy + 10.6f, 2.5f)
}

private fun DrawScope.symMotor(s: Float, cx: Float, cy: Float) {
    drawCircle(Color.White, 16f * s, Offset(cx * s, cy * s)); drawCircle(PartInk, 16f * s, Offset(cx * s, cy * s), style = Stroke(3f * s))
    lbl("M", cx * s, (cy + 6f) * s, 16f * s, PartInk)
}

/** NPN transistor centred at (cx, cy). Base lead to the left at cx-45; collector up-right, emitter down-right. */
private fun DrawScope.symNpn(s: Float, cx: Float, cy: Float, on: Boolean) {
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

private fun DrawScope.symOpAmp(s: Float, cx: Float, cy: Float, plusOnTop: Boolean) {
    val tri = Path().apply { moveTo((cx - 40f) * s, (cy - 44f) * s); lineTo((cx - 40f) * s, (cy + 44f) * s); lineTo((cx + 46f) * s, cy * s); close() }
    drawPath(tri, Color.White); drawPath(tri, PartInk, style = Stroke(3f * s, join = StrokeJoin.Round))
    val top = if (plusOnTop) "+" else "−"
    val bottom = if (plusOnTop) "−" else "+"
    lbl(top, (cx - 28f) * s, (cy - 17f) * s, 16f * s, PartInk)
    lbl(bottom, (cx - 28f) * s, (cy + 29f) * s, 16f * s, PartInk)
}

private fun DrawScope.symBlock(s: Float, x: Float, y: Float, w: Float, h: Float, title: String) {
    drawRoundRect(Color(0xFFDDF1EA), Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(8f * s))
    drawRoundRect(PartInk, Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(8f * s), style = Stroke(3f * s))
    lbl(title, (x + w / 2f) * s, (y + h / 2f + 6f) * s, 17f * s, PartInk)
}

// ---------------------------------------------------------------- plot helpers

private fun DrawScope.plotBox(s: Float, x: Float, y: Float, w: Float, h: Float) {
    drawRoundRect(Color(0xFFF1F7F5), Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(8f * s))
    for (i in 1..3) l(s, Color(0xFFDCE8E4), x, y + h * i / 4f, x + w, y + h * i / 4f, 1.5f)
    l(s, Grey, x, y + h, x + w, y + h, 2f); l(s, Grey, x, y, x, y + h, 2f)
}

/** fn maps u in [0,1] to a normalised value (0 = bottom, 1 = top). */
private fun DrawScope.plotCurve(s: Float, x: Float, y: Float, w: Float, h: Float, color: Color, width: Float = 3.5f, fn: (Float) -> Float) {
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

private fun DrawScope.dashed(s: Float, c: Color, x1: Float, y1: Float, x2: Float, y2: Float) =
    drawLine(c, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s), strokeWidth = 2f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f * s, 6f * s)))

// =============================================================== Module 06: RC circuit

@Composable
private fun RcSim() {
    var rExp by remember { mutableStateOf(4f) }
    var cExp by remember { mutableStateOf(-4f) }
    var vs by remember { mutableStateOf(5f) }
    var mode by remember { mutableStateOf(0) }
    val player = rememberPlayer(6f)
    val charging = mode == 0

    val r = logVal(rExp)
    val c = logVal(cExp)
    val tau = r * c
    val t = player.u * 5.0 * tau
    val vc = if (charging) vs * (1.0 - exp(-t / tau)) else vs * exp(-t / tau)
    val iNow = if (charging) (vs - vc) / r else vc / r
    val iStart = vs / r
    val energy = 0.5 * c * vc * vc

    SchChips(listOf("Charge through R", "Discharge through R"), mode) { mode = it; player.u = 0f; player.playing = false }

    SchCanvas(620f / 215f) { s, clock ->
        val live = if (iNow > 1e-9 && player.u < 1f) Live else Grey
        val charge = (vc / vs).toFloat().coerceIn(0f, 1f)
        wire(s, live, 80f, 98f, 80f, 50f, 150f, 50f)
        wire(s, live, 315f, 50f, 430f, 50f, 430f, 85f)
        wire(s, live, 430f, 165f, 430f, 190f, 80f, 190f, 80f, 152f)
        if (charging) {
            symBattery(s, 80f, 125f)
            symSwitch(s, 180f, 50f, true)
            wire(s, live, 210f, 50f, 235f, 50f)
        } else {
            wire(s, live, 80f, 98f, 80f, 152f)
            lbl("source removed", 80f * s, 170f * s, 10f * s, ToolMuted)
            wire(s, live, 150f, 50f, 235f, 50f)
        }
        symResistor(s, 275f, 50f)
        lbl("R ${formatOhms(r)}", 275f * s, 30f * s, 12f * s)
        // capacitor (vertical) with charge shown on the plates
        rotate(90f, Offset(430f * s, 125f * s)) { symCapacitor(s, 430f, 125f, polar = true) }
        drawRoundRect(Live.copy(alpha = 0.15f + 0.6f * charge), Offset(412f * s, 117f * s), Size(36f * s, 16f * s), CornerRadius(3f * s))
        lbl("C ${fmtF(c)}", 475f * s, 130f * s, 12f * s)
        // voltmeter across the capacitor
        wire(s, Grey, 430f, 70f, 540f, 70f, 540f, 108f)
        symMeter(s, 540f, 125f, "V")
        wire(s, Grey, 540f, 142f, 540f, 190f, 430f, 190f)
        lbl(volts(vc), 540f * s, 160f * s, 11f * s, ToolTeal)
        symGround(s, 255f, 190f)
        if (iNow > 1e-9 && player.u < 1f) {
            val speed = (0.25f + 0.75f * (iNow / iStart).toFloat())
            val ph = (clock * speed * 0.9f) % 1f
            if (charging) {
                flow(s, ph, Live, 80f, 98f, 80f, 50f, 430f, 50f, 430f, 85f)
                flow(s, ph, Live, 430f, 165f, 430f, 190f, 80f, 190f, 80f, 152f)
            } else {
                flow(s, ph, Live, 430f, 85f, 430f, 50f, 80f, 50f, 80f, 190f, 430f, 190f, 430f, 165f)
            }
        }
    }

    // v(t) plot with the τ marker
    Canvas(Modifier.fillMaxWidth().aspectRatio(620f / 200f)) {
        val s = size.width / 620f
        plotBox(s, 56f, 14f, 540f, 150f)
        val fn: (Float) -> Float = { u -> if (charging) 1f - exp(-5f * u) else exp(-5f * u) }
        plotCurve(s, 56f, 14f, 540f, 150f, ToolTeal, 4f, fn)
        val tauX = 56f + 540f * 0.2f
        val levelY = 14f + 150f * (1f - (if (charging) 0.632f else 0.368f))
        dashed(s, Live, tauX, 14f, tauX, 164f)
        dashed(s, Live, 56f, levelY, tauX, levelY)
        lbl(if (charging) "63.2% at τ" else "36.8% at τ", (tauX + 48f) * s, (levelY - 6f) * s, 11f * s, Live)
        val u = player.u
        drawCircle(Color.White, 8f * s, Offset((56f + 540f * u) * s, (14f + 150f * (1f - fn(u))) * s))
        drawCircle(Red, 6f * s, Offset((56f + 540f * u) * s, (14f + 150f * (1f - fn(u))) * s))
        lbl("0", 56f * s, 182f * s, 11f * s); lbl("τ", tauX * s, 182f * s, 11f * s, Live)
        lbl("5τ = ${fmtT(5 * tau)}", 560f * s, 182f * s, 11f * s)
        lbl(volts(vs.toDouble()), 38f * s, 22f * s, 11f * s); lbl("0 V", 38f * s, 166f * s, 11f * s)
        lbl("capacitor voltage Vc over time", 330f * s, 196f * s, 11f * s, ToolInk)
    }

    SchTiles(
        "Time constant τ = RC" to fmtT(tau),
        "Elapsed time" to fmtT(t),
        "Capacitor voltage" to volts(vc)
    )
    SchTiles(
        "Current" to formatAmps(iNow),
        "Stored energy ½CV²" to sig(energy * 1e3, 3) + " mJ"
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { if (player.u >= 1f) player.u = 0f; player.playing = !player.playing }) { Text(if (player.playing) "Pause" else "Play") }
        TextButton(onClick = { player.u = 0f; player.playing = false }) { Text("Reset") }
    }
    SchSlider("Time", "${sig(player.u * 5.0, 3)} τ", player.u, 0f..1f, 0.01f) { player.u = it; player.playing = false }
    SchSlider("Resistance R", formatOhms(r), rExp, 2f..5f, 0.05f) { rExp = it }
    SchSlider("Capacitance C", fmtF(c), cExp, -5f..-3f, 0.05f) { cExp = it }
    SchSlider("Supply voltage", volts(vs.toDouble()), vs, 1f..12f, 0.5f) { vs = it }
    HintText("Vc(t) = Vs(1 − e^(−t/RC)) while charging and Vs·e^(−t/RC) while discharging. After 5τ the capacitor is within 1% of its final value. Ideal parts: real capacitors add leakage and ESR.")
}

// =============================================================== Module 07: RL circuit and flyback diode

@Composable
private fun RlSim() {
    var vs by remember { mutableStateOf(5f) }
    var rExp by remember { mutableStateOf(2f) }
    var lExp by remember { mutableStateOf(-1f) }
    var mode by remember { mutableStateOf(0) }
    val player = rememberPlayer(6f)
    val rising = mode == 0

    val r = logVal(rExp)
    val l = logVal(lExp)
    val tau = l / r
    val iMax = vs / r
    val t = player.u * 5.0 * tau
    val iNow = if (rising) iMax * (1.0 - exp(-t / tau)) else iMax * exp(-t / tau)
    val vL = if (rising) vs * exp(-t / tau) else -0.7
    val energy = 0.5 * l * iNow * iNow

    SchChips(listOf("Switch ON: current rises", "Switch OFF: flyback decay"), mode) { mode = it; player.u = 0f; player.playing = false }

    SchCanvas(620f / 215f) { s, clock ->
        val live = if (iNow > 1e-6 * iMax && player.u < 1f) Live else Grey
        val mainLive = if (rising) live else Grey
        wire(s, mainLive, 80f, 98f, 80f, 50f, 135f, 50f)
        wire(s, mainLive, 195f, 50f, 214f, 50f)
        wire(s, mainLive, 286f, 50f, 360f, 50f)
        wire(s, mainLive, 440f, 50f, 520f, 50f, 520f, 190f, 80f, 190f, 80f, 152f)
        symBattery(s, 80f, 125f)
        symSwitch(s, 165f, 50f, rising)
        symResistor(s, 250f, 50f, 36f)
        lbl("R ${formatOhms(r)}", 250f * s, 30f * s, 11f * s)
        symInductor(s, 400f, 50f)
        lbl("L ${fmtH(l)}", 400f * s, 30f * s, 11f * s)
        // flyback diode across the coil: anode at the right, cathode at the supply-positive side
        wire(s, if (rising) Grey else live, 350f, 50f, 350f, 120f, 360f, 120f)
        wire(s, if (rising) Grey else live, 440f, 120f, 450f, 120f, 450f, 50f)
        rotate(180f, Offset(400f * s, 120f * s)) { symDiode(s, 400f, 120f, 40f, if (!rising) Live else PartInk) }
        lbl("flyback diode", 400f * s, 150f * s, 11f * s)
        symGround(s, 300f, 190f)
        if (iNow > 1e-6 * iMax && player.u < 1f) {
            val ph = (clock * (0.25f + 0.75f * (iNow / iMax).toFloat()) * 0.9f) % 1f
            if (rising) flow(s, ph, Live, 80f, 98f, 80f, 50f, 520f, 50f, 520f, 190f, 80f, 190f, 80f, 152f)
            else flow(s, ph, Live, 360f, 50f, 440f, 50f, 450f, 50f, 450f, 120f, 350f, 120f, 350f, 50f)
        }
    }

    Canvas(Modifier.fillMaxWidth().aspectRatio(620f / 200f)) {
        val s = size.width / 620f
        plotBox(s, 56f, 14f, 540f, 150f)
        val fn: (Float) -> Float = { u -> if (rising) 1f - exp(-5f * u) else exp(-5f * u) }
        plotCurve(s, 56f, 14f, 540f, 150f, ToolTeal, 4f, fn)
        val tauX = 56f + 540f * 0.2f
        val levelY = 14f + 150f * (1f - (if (rising) 0.632f else 0.368f))
        dashed(s, Live, tauX, 14f, tauX, 164f); dashed(s, Live, 56f, levelY, tauX, levelY)
        lbl(if (rising) "63.2% at τ" else "36.8% at τ", (tauX + 48f) * s, (levelY - 6f) * s, 11f * s, Live)
        val u = player.u
        drawCircle(Color.White, 8f * s, Offset((56f + 540f * u) * s, (14f + 150f * (1f - fn(u))) * s))
        drawCircle(Red, 6f * s, Offset((56f + 540f * u) * s, (14f + 150f * (1f - fn(u))) * s))
        lbl("0", 56f * s, 182f * s, 11f * s); lbl("τ", tauX * s, 182f * s, 11f * s, Live); lbl("5τ = ${fmtT(5 * tau)}", 560f * s, 182f * s, 11f * s)
        lbl(formatAmps(iMax), 34f * s, 22f * s, 10f * s); lbl("0", 38f * s, 166f * s, 11f * s)
        lbl("coil current I over time", 330f * s, 196f * s, 11f * s, ToolInk)
    }

    SchTiles("Time constant τ = L/R" to fmtT(tau), "Coil current" to formatAmps(iNow), "Final current" to formatAmps(iMax))
    SchTiles("Voltage across coil" to (if (rising) volts(vL) else "−0.7 V (clamped)"), "Stored energy ½LI²" to sig(energy * 1e3, 3) + " mJ")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { if (player.u >= 1f) player.u = 0f; player.playing = !player.playing }) { Text(if (player.playing) "Pause" else "Play") }
        TextButton(onClick = { player.u = 0f; player.playing = false }) { Text("Reset") }
    }
    SchSlider("Time", "${sig(player.u * 5.0, 3)} τ", player.u, 0f..1f, 0.01f) { player.u = it; player.playing = false }
    SchSlider("Supply voltage", volts(vs.toDouble()), vs, 1f..12f, 0.5f) { vs = it }
    SchSlider("Resistance R", formatOhms(r), rExp, 1f..3f, 0.05f) { rExp = it }
    SchSlider("Inductance L", fmtH(l), lExp, -2f..0f, 0.05f) { lExp = it }
    HintText("I(t) = (Vs/R)(1 − e^(−tR/L)) after switch-on. On switch-off the coil current cannot stop instantly: the flyback diode gives it a path, so the voltage clamps near −0.7 V instead of spiking. Ideal coil: real ones also have winding resistance and saturation current.")
}

// =============================================================== Module 08: transistor switch

@Composable
private fun TransistorSim() {
    var vin by remember { mutableStateOf(5f) }
    var rbExp by remember { mutableStateOf(3f) }
    var vcc by remember { mutableStateOf(12f) }
    var rlExp by remember { mutableStateOf(2f) }
    var load by remember { mutableStateOf(0) }

    val rb = logVal(rbExp)
    val rl = logVal(rlExp)
    val beta = 100.0
    val vbe = 0.7
    val ib = if (vin > vbe) (vin - vbe) / rb else 0.0
    val icSat = (vcc - 0.2) / rl
    val icWanted = beta * ib
    val ic = min(icWanted, icSat)
    val saturated = ib > 0 && icWanted >= icSat
    val vce = if (ib <= 0) vcc.toDouble() else max(0.2, vcc - ic * rl)
    val pQ = vce * ic
    val state = when { ib <= 0.0 -> "Cutoff (OFF)"; saturated -> "Saturation (ON)"; else -> "Active (linear)" }
    val rbForced = if (vin > vbe) (vin - vbe) / (icSat / 10.0) else 0.0
    val glow = (ic / icSat).toFloat().coerceIn(0f, 1f)

    SchChips(listOf("Lamp load", "Motor load + flyback diode"), load) { load = it }

    SchCanvas(620f / 240f) { s, clock ->
        val on = ic > 1e-6
        val live = if (on) Live else Grey
        wire(s, live, 440f, 98f, 440f, 22f, 292f, 22f, 292f, 32f)
        wire(s, live, 292f, 64f, 292f, 75f)
        wire(s, live, 292f, 175f, 292f, 200f, 440f, 200f, 440f, 152f)
        wire(s, if (ib > 0) Live else Grey, 50f, 142f, 50f, 125f, 110f, 125f)
        wire(s, if (ib > 0) Live else Grey, 190f, 125f, 225f, 125f)
        wire(s, Grey, 50f, 178f, 50f, 200f, 292f, 200f)
        symBattery(s, 440f, 125f)
        lbl("Vcc ${volts(vcc.toDouble())}", 440f * s, 222f * s, 11f * s)
        symSource(s, 50f, 160f, "Vin")
        lbl(volts(vin.toDouble()), 50f * s, 195f * s, 10f * s, ToolTeal)
        symResistor(s, 150f, 125f)
        lbl("Rb ${formatOhms(rb)}", 150f * s, 106f * s, 11f * s)
        symNpn(s, 270f, 125f, on)
        if (load == 0) symLamp(s, 292f, 48f, glow) else {
            symMotor(s, 292f, 48f)
            // flyback diode across the motor, cathode toward Vcc
            wire(s, Grey, 350f, 22f, 350f, 75f, 292f, 75f)
            rotate(-90f, Offset(350f * s, 48f * s)) { symDiode(s, 350f, 48.5f, 26.5f) }
            lbl("flyback", 385f * s, 52f * s, 10f * s)
        }
        lbl("RL ${formatOhms(rl)}", 262f * s, 52f * s, 11f * s, ToolMuted, Paint.Align.RIGHT)
        lbl("C", 322f * s, 78f * s, 11f * s); lbl("E", 322f * s, 178f * s, 11f * s); lbl("B", 232f * s, 118f * s, 11f * s)
        symGround(s, 150f, 200f)
        if (on) flow(s, (clock * (0.25f + 0.75f * glow) * 0.9f) % 1f, Live, 440f, 98f, 440f, 22f, 292f, 22f, 292f, 75f, 292f, 175f, 292f, 200f, 440f, 200f, 440f, 152f)
        if (ib > 0) flow(s, (clock * 0.5f) % 1f, Live, 50f, 142f, 50f, 125f, 225f, 125f)
    }

    // transfer characteristic: collector current against input voltage
    Canvas(Modifier.fillMaxWidth().aspectRatio(620f / 200f)) {
        val s = size.width / 620f
        plotBox(s, 56f, 14f, 540f, 150f)
        val icFor: (Double) -> Double = { v -> val b = if (v > vbe) (v - vbe) / rb else 0.0; min(beta * b, icSat) }
        val top = max(icSat * 1.1, 1e-6)
        plotCurve(s, 56f, 14f, 540f, 150f, ToolTeal, 4f) { u -> (icFor(u * 5.0) / top).toFloat() }
        val px = 56f + 540f * (vin / 5f)
        val py = 14f + 150f * (1f - (ic / top).toFloat())
        dashed(s, Live, px, 14f, px, 164f)
        drawCircle(Color.White, 8f * s, Offset(px * s, py * s)); drawCircle(Red, 6f * s, Offset(px * s, py * s))
        dashed(s, Grey, 56f, 14f + 150f * (1f - (icSat / top).toFloat()), 596f, 14f + 150f * (1f - (icSat / top).toFloat()))
        lbl("saturation limit ${formatAmps(icSat)}", 440f * s, (14f + 150f * (1f - (icSat / top).toFloat()) - 5f) * s, 10f * s, ToolMuted)
        lbl("0 V", 56f * s, 182f * s, 11f * s); lbl("0.7 V turn-on", (56f + 540f * 0.14f) * s, 182f * s, 10f * s); lbl("5 V", 590f * s, 182f * s, 11f * s)
        lbl("collector current Ic against input voltage Vin", 330f * s, 196f * s, 11f * s, ToolInk)
    }

    SchTiles("State" to state, "Base current Ib" to formatAmps(ib), "Collector current Ic" to formatAmps(ic))
    SchTiles("Vce across switch" to volts(vce), "Power in transistor" to sig(pQ * 1000, 3) + " mW")
    SchSlider("Input voltage Vin", volts(vin.toDouble()), vin, 0f..5f, 0.1f) { vin = it }
    SchSlider("Base resistor Rb", formatOhms(rb), rbExp, 2f..5f, 0.05f) { rbExp = it }
    SchSlider("Load resistance RL", formatOhms(rl), rlExp, 1.3f..3f, 0.05f) { rlExp = it }
    SchSlider("Load supply Vcc", volts(vcc.toDouble()), vcc, 5f..24f, 1f) { vcc = it }
    HintText(
        if (vin <= vbe) "Vin is below about 0.7 V, so no base current flows and the transistor is off. The load gets no current."
        else if (!saturated) "The transistor is in its active region: Vce is still high, so it dissipates heat and the load is not fully on. For a switch, make Rb smaller so the transistor saturates."
        else "Saturated: Vce is only about 0.2 V, so little power is wasted in the transistor. A common design rule is to supply at least Ic ÷ 10 as base current. For this load that means Rb of roughly ${formatOhms(rbForced)} or lower."
    )
    HintText("Model: Vbe = 0.7 V, typical β = 100, Vce(sat) = 0.2 V. Real β varies a lot between parts, so design with the datasheet's forced β, not the typical value.")
}

// =============================================================== Module 09: op-amp

@Composable
private fun OpAmpSim() {
    var config by remember { mutableStateOf(1) }
    var rfExp by remember { mutableStateOf(4f) }
    var rgExp by remember { mutableStateOf(4f) }
    var amp by remember { mutableStateOf(2f) }

    val rf = logVal(rfExp)
    val rg = logVal(rgExp)
    val gain = when (config) { 0 -> 1.0; 1 -> 1.0 + rf / rg; else -> -rf / rg }
    val rail = 10.5
    val peakOut = abs(gain) * amp
    val clipping = peakOut > rail

    SchChips(listOf("Follower", "Non-inverting", "Inverting"), config) { config = it }

    SchCanvas(620f / 240f) { s, _ ->
        val plusTop = config != 2
        symOpAmp(s, 330f, 95f, plusTop)
        wire(s, PartInk, 375f, 95f, 502f, 95f)
        symMeter(s, 520f, 95f, "Vo")
        lbl("supplies ±12 V", 560f * s, 30f * s, 10f * s)
        when (config) {
            0 -> {
                symSource(s, 60f, 100f, "", ac = true); wire(s, PartInk, 60f, 82f, 60f, 73f, 290f, 73f); symGround(s, 60f, 118f)
                wire(s, PartInk, 400f, 95f, 400f, 150f, 250f, 150f, 250f, 117f, 290f, 117f)
                lbl("feedback wire", 325f * s, 168f * s, 11f * s)
            }
            1 -> {
                symSource(s, 60f, 100f, "", ac = true); wire(s, PartInk, 60f, 82f, 60f, 73f, 290f, 73f); symGround(s, 60f, 118f)
                wire(s, PartInk, 400f, 95f, 400f, 150f, 365f, 150f)
                symResistor(s, 325f, 150f); lbl("Rf ${formatOhms(rf)}", 325f * s, 132f * s, 11f * s)
                wire(s, PartInk, 285f, 150f, 250f, 150f, 250f, 117f, 290f, 117f)
                wire(s, PartInk, 250f, 150f, 250f, 154f)
                rotate(90f, Offset(250f * s, 178f * s)) { symResistor(s, 250f, 178f, 24f) }
                lbl("Rg ${formatOhms(rg)}", 205f * s, 182f * s, 11f * s, ToolMuted, Paint.Align.RIGHT)
                symGround(s, 250f, 202f)
            }
            else -> {
                symSource(s, 50f, 100f, "", ac = true); wire(s, PartInk, 50f, 82f, 50f, 73f, 110f, 73f)
                symGround(s, 50f, 118f)
                symResistor(s, 150f, 73f); lbl("Rg ${formatOhms(rg)}", 150f * s, 55f * s, 11f * s)
                wire(s, PartInk, 190f, 73f, 290f, 73f)
                wire(s, PartInk, 250f, 73f, 250f, 28f, 285f, 28f)
                symResistor(s, 325f, 28f); lbl("Rf ${formatOhms(rf)}", 325f * s, 12f * s, 11f * s)
                wire(s, PartInk, 365f, 28f, 400f, 28f, 400f, 95f)
                wire(s, PartInk, 290f, 117f, 250f, 117f, 250f, 135f); symGround(s, 250f, 135f)
            }
        }
    }

    // waveforms: input and output, with the supply-rail clipping limits
    SchCanvas(620f / 210f) { s, clock ->
        plotBox(s, 56f, 14f, 540f, 150f)
        val mid = 14f + 75f
        val vToY = { v: Double -> (mid - v / 12.0 * 75.0).toFloat() }
        l(s, Grey, 56f, mid, 596f, mid, 1.5f)
        dashed(s, Red, 56f, vToY(rail), 596f, vToY(rail)); dashed(s, Red, 56f, vToY(-rail), 596f, vToY(-rail))
        lbl("+${sig(rail)} V rail limit", 520f * s, (vToY(rail) - 4f) * s, 10f * s, Red)
        lbl("−${sig(rail)} V rail limit", 520f * s, (vToY(-rail) + 12f) * s, 10f * s, Red)
        val shift = clock * 0.35f
        val pin = Path(); val pout = Path()
        val n = 160
        for (i in 0..n) {
            val u = i.toFloat() / n
            val x = (56f + u * 540f) * s
            val vin = amp * sin(2.0 * PI * (u * 2.0 - shift))
            val vout = (gain * vin).coerceIn(-rail, rail)
            if (i == 0) { pin.moveTo(x, vToY(vin) * s); pout.moveTo(x, vToY(vout) * s) } else { pin.lineTo(x, vToY(vin) * s); pout.lineTo(x, vToY(vout) * s) }
        }
        drawPath(pin, ToolTeal, style = Stroke(3.2f * s, cap = StrokeCap.Round))
        drawPath(pout, Live, style = Stroke(3.8f * s, cap = StrokeCap.Round))
        lbl("input", 90f * s, 182f * s, 11f * s, ToolTeal); lbl("output", 150f * s, 182f * s, 11f * s, Live)
        lbl("Vin and Vout over time", 360f * s, 198f * s, 11f * s, ToolInk)
    }

    SchTiles("Voltage gain" to sig(gain, 3) + "×", "Output peak" to volts(min(peakOut, rail)), "Clipping" to if (clipping) "YES" else "No")
    if (config != 0) {
        SchSlider("Feedback resistor Rf", formatOhms(rf), rfExp, 3f..5f, 0.05f) { rfExp = it }
        SchSlider("Input resistor Rg", formatOhms(rg), rgExp, 3f..5f, 0.05f) { rgExp = it }
    }
    SchSlider("Input amplitude (peak)", volts(amp.toDouble()), amp, 0.1f..5f, 0.1f) { amp = it }
    HintText(
        when (config) {
            0 -> "Voltage follower: output = input (gain 1). It copies a voltage while drawing almost no current from the source, which is why it buffers sensors."
            1 -> "Non-inverting amplifier: gain = 1 + Rf/Rg = ${sig(gain, 3)}. The output has the same sign as the input."
            else -> "Inverting amplifier: gain = −Rf/Rg = ${sig(gain, 3)}. The output is upside-down relative to the input."
        } + if (clipping) " The output would need to exceed the supply rails, so the peaks are clipped flat. Reduce the gain or the input to avoid distortion." else ""
    )
    HintText("Ideal op-amp with ±12 V supplies and about 1.5 V of headroom. Real op-amps also have limited bandwidth, offset voltage and input bias current.")
}

// =============================================================== Module 10: 555 astable

@Composable
private fun Timer555Sim() {
    var r1Exp by remember { mutableStateOf(3.3f) }
    var r2Exp by remember { mutableStateOf(4.8f) }
    var cExp by remember { mutableStateOf(-5f) }
    var vcc by remember { mutableStateOf(9f) }

    val r1 = logVal(r1Exp)
    val r2 = logVal(r2Exp)
    val c = logVal(cExp)
    val tHigh = 0.693 * (r1 + r2) * c
    val tLow = 0.693 * r2 * c
    val period = tHigh + tLow
    val freq = 1.0 / period
    val duty = tHigh / period

    SchCanvas(620f / 235f) { s, clock ->
        val blink = freq <= 4.0
        val phase = ((clock * freq) % 1.0)
        val ledOn = if (blink) phase < duty else true
        val ledGlow = if (blink) (if (phase < duty) 1f else 0f) else duty.toFloat()
        // timing network (left): Vcc - R1 - node A (pin 7) - R2 - node B (pins 6 and 2) - C - ground
        wire(s, PartInk, 150f, 22f, 360f, 22f, 360f, 50f)
        wire(s, PartInk, 300f, 22f, 300f, 50f)
        rotate(90f, Offset(150f * s, 50f * s)) { symResistor(s, 150f, 50f, 28f) }
        lbl("R1 ${formatOhms(r1)}", 134f * s, 54f * s, 10f * s, ToolMuted, Paint.Align.RIGHT)
        wire(s, PartInk, 150f, 78f, 270f, 78f)
        rotate(90f, Offset(150f * s, 106f * s)) { symResistor(s, 150f, 106f, 28f) }
        lbl("R2 ${formatOhms(r2)}", 134f * s, 110f * s, 10f * s, ToolMuted, Paint.Align.RIGHT)
        wire(s, PartInk, 150f, 134f, 205f, 134f, 205f, 103f, 270f, 103f)
        wire(s, PartInk, 205f, 134f, 205f, 123f, 270f, 123f)
        wire(s, PartInk, 150f, 134f, 150f, 150f)
        rotate(90f, Offset(150f * s, 178f * s)) { symCapacitor(s, 150f, 178f, polar = true) }
        lbl("C ${fmtF(c)}", 134f * s, 182f * s, 10f * s, ToolMuted, Paint.Align.RIGHT)
        symGround(s, 150f, 206f)
        // 555 body
        symBlock(s, 270f, 50f, 120f, 130f, "555")
        lbl("7 DIS", 276f * s, 82f * s, 10f * s, ToolMuted, Paint.Align.LEFT)
        lbl("6 THR", 276f * s, 107f * s, 10f * s, ToolMuted, Paint.Align.LEFT)
        lbl("2 TRIG", 276f * s, 127f * s, 10f * s, ToolMuted, Paint.Align.LEFT)
        lbl("8 VCC", 360f * s, 68f * s, 10f * s, ToolMuted)
        lbl("4 RST", 300f * s, 68f * s, 10f * s, ToolMuted)
        lbl("3 OUT", 384f * s, 107f * s, 10f * s, ToolMuted, Paint.Align.RIGHT)
        lbl("1 GND", 330f * s, 172f * s, 10f * s, ToolMuted)
        wire(s, PartInk, 330f, 180f, 330f, 205f, 560f, 205f); symGround(s, 330f, 205f)
        // output: resistor and LED to ground
        wire(s, if (ledOn) Live else PartInk, 390f, 103f, 434f, 103f)
        symResistor(s, 470f, 103f, 36f); lbl("330 Ω", 470f * s, 86f * s, 10f * s)
        wire(s, if (ledOn) Live else PartInk, 506f, 103f, 560f, 103f, 560f, 111f)
        wire(s, PartInk, 560f, 159f, 560f, 205f)
        rotate(90f, Offset(560f * s, 135f * s)) { symDiode(s, 560f, 135f, 24f, PartInk) }
        if (ledOn) for (i in 3 downTo 1) drawCircle(Color(0xFFFACC15).copy(alpha = ledGlow * 0.16f), (10f + i * 8f) * s, Offset(592f * s, 135f * s))
        drawCircle(Color(0xFFFACC15).copy(alpha = 0.15f + 0.85f * ledGlow), 9f * s, Offset(592f * s, 135f * s))
        lbl("LED", 592f * s, 166f * s, 10f * s)
        lbl("Vcc ${volts(vcc.toDouble())}", 100f * s, 22f * s, 11f * s, ToolInk)
    }

    // capacitor voltage (top) and output (bottom), scrolling
    SchCanvas(620f / 215f) { s, clock ->
        plotBox(s, 56f, 10f, 540f, 105f)
        plotBox(s, 56f, 128f, 540f, 54f)
        val visible = 3.0
        val scroll = ((clock * 0.6f) % 1f).toDouble()
        val lowV = 1.0 / 3.0
        val highV = 2.0 / 3.0
        val pc = Path(); val po = Path()
        val n = 220
        for (i in 0..n) {
            val x = i.toDouble() / n
            val pos = ((x * visible + scroll) % 1.0)
            val inHigh = pos < duty
            val vNorm = if (inHigh) {
                val tt = pos * period
                1.0 - (1.0 - lowV) * exp(-tt / ((r1 + r2) * c))
            } else {
                val tt = (pos - duty) * period
                highV * exp(-tt / (r2 * c))
            }
            val vc = vNorm.coerceIn(lowV - 0.001, highV + 0.001).toFloat()
            val py = (10f + 105f * (1f - (vc * 1.5f - 0.2f).coerceIn(0f, 1f)))
            val xx = (56f + x.toFloat() * 540f) * s
            if (i == 0) pc.moveTo(xx, py * s) else pc.lineTo(xx, py * s)
            val oy = if (inHigh) 136f else 174f
            if (i == 0) po.moveTo(xx, oy * s) else po.lineTo(xx, oy * s)
        }
        l(s, Red.copy(alpha = 0.6f), 56f, 10f + 105f * (1f - (highV * 1.5f - 0.2f).toFloat()), 596f, 10f + 105f * (1f - (highV * 1.5f - 0.2f).toFloat()), 1.5f)
        l(s, Blue.copy(alpha = 0.6f), 56f, 10f + 105f * (1f - (lowV * 1.5f - 0.2f).toFloat()), 596f, 10f + 105f * (1f - (lowV * 1.5f - 0.2f).toFloat()), 1.5f)
        lbl("⅔ Vcc", 36f * s, (10f + 105f * (1f - (highV * 1.5f - 0.2f).toFloat()) + 4f) * s, 10f * s, Red)
        lbl("⅓ Vcc", 36f * s, (10f + 105f * (1f - (lowV * 1.5f - 0.2f).toFloat()) + 4f) * s, 10f * s, Blue)
        drawPath(pc, ToolTeal, style = Stroke(3.5f * s, join = StrokeJoin.Round))
        drawPath(po, Live, style = Stroke(3.5f * s, join = StrokeJoin.Round))
        lbl("Capacitor voltage (pins 2 and 6)", 330f * s, 26f * s, 10f * s, ToolInk)
        lbl("Output (pin 3)", 330f * s, 198f * s, 10f * s, ToolInk)
    }

    SchTiles("Frequency" to fmtHz(freq), "Period" to fmtT(period), "Duty cycle" to "${sig(duty * 100, 3)} %")
    SchTiles("Output HIGH time" to fmtT(tHigh), "Output LOW time" to fmtT(tLow))
    SchSlider("R1", formatOhms(r1), r1Exp, 3f..5f, 0.05f) { r1Exp = it }
    SchSlider("R2", formatOhms(r2), r2Exp, 3f..6f, 0.05f) { r2Exp = it }
    SchSlider("Timing capacitor C", fmtF(c), cExp, -8f..-4f, 0.05f) { cExp = it }
    SchSlider("Supply voltage", volts(vcc.toDouble()), vcc, 5f..15f, 1f) { vcc = it }
    HintText("f = 1.44 ÷ ((R1 + 2R2) × C). HIGH time = 0.693(R1 + R2)C and LOW time = 0.693 × R2 × C, so the duty cycle is always above 50% in this basic circuit. The frequency does not depend on the supply voltage because the 1/3 and 2/3 thresholds scale with it.")
    HintText(if (freq <= 4.0) "At this speed the LED blinks in real time. Above about 4 Hz it looks steadily lit, and its brightness follows the duty cycle." else "Too fast to see as blinking: the LED looks steadily lit, with brightness following the duty cycle.")
}
