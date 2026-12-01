package ng.eazylife.app

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * Animated Canvas scenes for the 20 Arduino project simulations. Each scene is a pure
 * function of the simulation state, so the existing controls drive it live. Animation
 * (moving current, rotating parts, rising water, radiating sound) runs on a frame clock.
 */

private val Warm = Color(0xFFFACC15)
private val Hot = Color(0xFFDC2626)
private val WaterBlue = Color(0xFF69BDE5)
private val WireGrey = Color(0xFFB8C4C1)
private val Orange = Color(0xFFF59E0B)
private val Green = Color(0xFF36A76C)
private val Dark = Color(0xFF19332F)
private val Slate = Color(0xFF475569)

// ---------------------------------------------------------------- infrastructure

private class SceneClock { var t by mutableStateOf(0f) }

@Composable
private fun rememberSceneClock(): SceneClock {
    val clock = remember { SceneClock() }
    LaunchedEffect(Unit) {
        var start = 0L
        while (true) {
            withFrameNanos { now ->
                if (start == 0L) start = now
                clock.t = (now - start) / 1_000_000_000f
            }
        }
    }
    return clock
}

private class Spin { var angle by mutableStateOf(0f) }

@Composable
private fun rememberSpin(degPerSec: Float): Spin {
    val spin = remember { Spin() }
    val rate by rememberUpdatedState(degPerSec)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) spin.angle = (spin.angle + rate * (now - last) / 1_000_000_000f) % 360f
                last = now
            }
        }
    }
    return spin
}

@Composable
private fun SceneCanvas(height: Float = 280f, draw: DrawScope.(Float, Float) -> Unit) {
    val clock = rememberSceneClock()
    Canvas(Modifier.fillMaxWidth().aspectRatio(620f / height)) {
        this.draw(size.width / 620f, clock.t)
    }
}

private fun rad(deg: Float) = (deg * PI / 180.0).toFloat()

private fun DrawScope.txt(text: String, x: Float, y: Float, px: Float, color: Color = ToolMuted, align: Paint.Align = Paint.Align.CENTER, mono: Boolean = false) {
    val paint = Paint().apply {
        isAntiAlias = true
        textAlign = align
        textSize = px
        this.color = color.toArgb()
        typeface = if (mono) Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) else Typeface.DEFAULT_BOLD
    }
    drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
}

private fun DrawScope.poly(color: Color, alpha: Float, vararg pts: Offset) {
    val path = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
        close()
    }
    drawPath(path, color, alpha)
}

private fun DrawScope.line(color: Color, a: Offset, b: Offset, w: Float) =
    drawLine(color, a, b, strokeWidth = w, cap = StrokeCap.Round)

private fun DrawScope.glow(c: Offset, r: Float, color: Color, strength: Float) {
    for (i in 4 downTo 1) drawCircle(color.copy(alpha = (strength * 0.14f).coerceIn(0f, 1f)), r * (0.4f + i * 0.22f), c)
}

private fun DrawScope.waves(c: Offset, s: Float, t: Float, color: Color, dirDeg: Float) {
    for (i in 0..2) {
        val ph = (t * 1.3f + i / 3f) % 1f
        val r = (14f + ph * 46f) * s
        drawArc(
            color.copy(alpha = (1f - ph) * 0.9f), dirDeg - 35f, 70f, false,
            Offset(c.x - r, c.y - r), Size(2 * r, 2 * r), style = Stroke(3f * s, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.bar(x: Float, y: Float, w: Float, h: Float, s: Float, frac: Float, color: Color) {
    drawRoundRect(Color(0xFFD4E1DC), Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(h / 2f * s))
    if (frac > 0.01f) drawRoundRect(color, Offset(x * s, y * s), Size(w * s * frac.coerceIn(0f, 1f), h * s), CornerRadius(h / 2f * s))
}

private fun DrawScope.dotsAlong(points: List<Offset>, phase: Float, s: Float, color: Color = Orange) {
    if (points.size < 2) return
    val lens = (0 until points.size - 1).map { (points[it + 1] - points[it]).getDistance() }
    val total = lens.sum()
    if (total <= 0f) return
    val n = max(2, (total / (30f * s)).toInt())
    for (i in 0 until n) {
        var d = ((i.toFloat() / n + phase) % 1f) * total
        var seg = 0
        while (seg < lens.size - 1 && d > lens[seg]) { d -= lens[seg]; seg++ }
        val tt = if (lens[seg] > 0f) d / lens[seg] else 0f
        drawCircle(color, 4.5f * s, points[seg] + (points[seg + 1] - points[seg]) * tt)
    }
}

private fun DrawScope.person(cx: Float, ground: Float, s: Float, swing: Float, color: Color) {
    fun o(x: Float, y: Float) = Offset(x * s, y * s)
    val w = 5f * s
    drawCircle(color, 11f * s, o(cx, ground - 72f))
    line(color, o(cx, ground - 60f), o(cx, ground - 28f), w)
    line(color, o(cx, ground - 28f), o(cx - swing, ground), w)
    line(color, o(cx, ground - 28f), o(cx + swing, ground), w)
    line(color, o(cx, ground - 52f), o(cx + swing * 0.8f, ground - 30f), w)
    line(color, o(cx, ground - 52f), o(cx - swing * 0.8f, ground - 30f), w)
}

private fun DrawScope.tank(x: Float, y: Float, w: Float, h: Float, s: Float, frac: Float, t: Float, water: Color = WaterBlue) {
    val top = y + h - frac.coerceIn(0f, 1f) * h
    if (frac > 0.005f) {
        val p = Path().apply {
            moveTo(x * s, top * s)
            var px = 0f
            while (px <= w) { lineTo((x + px) * s, (top + 2.5f * sin(px / 16f + t * 3f)) * s); px += 4f }
            lineTo((x + w) * s, (y + h) * s); lineTo(x * s, (y + h) * s); close()
        }
        drawPath(p, water.copy(alpha = 0.9f))
    }
    drawRoundRect(Slate, Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(8f * s), style = Stroke(4f * s))
}

private fun DrawScope.buzzer(c: Offset, s: Float, t: Float, on: Boolean) {
    drawRoundRect(if (on) Hot else Slate, Offset(c.x - 18f * s, c.y - 15f * s), Size(36f * s, 30f * s), CornerRadius(6f * s))
    drawCircle(Color.White.copy(alpha = 0.85f), 5f * s, c)
    if (on && (t * 4f) % 1f < 0.7f) waves(Offset(c.x + 22f * s, c.y), s, t, Hot, 0f)
}

private fun DrawScope.bulb(c: Offset, r: Float, on: Boolean, strength: Float = 1f) {
    if (on) glow(c, r * 2.4f, Warm, strength)
    drawCircle(if (on) Warm.copy(alpha = 0.35f + 0.65f * strength) else Color(0xFF94A3B8), r, c)
    drawCircle(Color(0x33000000), r, c, style = Stroke(r * 0.12f))
}

private fun DrawScope.flame(cx: Float, base: Float, h: Float, w: Float, t: Float, s: Float) {
    fun layer(scale: Float, color: Color, seed: Float) {
        val sway = sin(t * 9f + seed) * 5f * scale
        val p = Path().apply {
            moveTo((cx - w * scale) * s, base * s)
            quadraticBezierTo((cx - w * 0.9f * scale) * s, (base - h * 0.5f * scale) * s, (cx + sway) * s, (base - h * scale * (0.92f + 0.08f * sin(t * 13f + seed))) * s)
            quadraticBezierTo((cx + w * 0.9f * scale) * s, (base - h * 0.5f * scale) * s, (cx + w * scale) * s, base * s)
            close()
        }
        drawPath(p, color)
    }
    layer(1f, Color(0xFFEF6C1A), 0f)
    layer(0.68f, Color(0xFFFFB02E), 1.7f)
    layer(0.38f, Color(0xFFFFF1A8), 3.1f)
}

// ---------------------------------------------------------------- 01 PIR

@Composable
internal fun PirScene(active: Boolean) = SceneCanvas { s, t ->
    fun o(x: Float, y: Float) = Offset(x * s, y * s)
    line(WireGrey, o(20f, 245f), o(600f, 245f), 3f * s)
    poly(ToolTeal, if (active) 0.24f else 0.08f, o(300f, 92f), o(120f, 245f), o(480f, 245f))
    val wc = if (active) Orange else WireGrey
    val w1 = listOf(o(322f, 70f), o(440f, 70f), o(484f, 70f))
    val w2 = listOf(o(440f, 70f), o(440f, 140f), o(516f, 140f))
    line(wc, w1[0], w1[2], 4f * s); line(wc, w2[0], w2[1], 4f * s); line(wc, w2[1], w2[2], 4f * s)
    if (active) { dotsAlong(w1, (t * 0.8f) % 1f, s); dotsAlong(w2, (t * 0.8f) % 1f, s) }

    drawRoundRect(Dark, o(278f, 52f), Size(44f * s, 36f * s), CornerRadius(7f * s))
    drawCircle(Color.White, 11f * s, o(300f, 70f))
    drawCircle(if (active) Hot else Color(0xFF94A3B8), 5f * s, o(300f, 70f))
    txt("PIR", 300f * s, 44f * s, 12f * s, ToolInk)
    txt(if (active) "OUT = HIGH" else "OUT = LOW", 300f * s, 110f * s, 11f * s, if (active) ToolTeal else ToolMuted)

    line(Slate, o(500f, 14f), o(500f, 54f), 3f * s)
    bulb(o(500f, 70f), 16f * s, active)
    txt("LAMP", 500f * s, 106f * s, 11f * s, ToolInk)
    buzzer(o(540f, 140f), s, t, active)
    txt("BUZZER", 540f * s, 176f * s, 11f * s, ToolInk)

    val px = if (active) 300f + 125f * sin(t * 1.5f) else 160f
    person(px, 245f, s, if (active) 13f * sin(t * 7f) else 0f, if (active) ToolTeal else Slate)
}

// ---------------------------------------------------------------- 02 digital I/O

@Composable
internal fun DigitalIoScene(pressed: Boolean) = SceneCanvas { s, t ->
    fun o(x: Float, y: Float) = Offset(x * s, y * s)
    val wc = if (pressed) Orange else WireGrey
    val a = listOf(o(140f, 120f), o(240f, 120f))
    val b = listOf(o(380f, 120f), o(470f, 120f))
    line(wc, a[0], a[1], 4f * s); line(wc, b[0], b[1], 4f * s)
    if (pressed) { dotsAlong(a, (t * 0.9f) % 1f, s); dotsAlong(b, (t * 0.9f) % 1f, s) }

    // push button
    drawRoundRect(Color(0xFF334155), o(50f, 100f), Size(90f * s, 50f * s), CornerRadius(8f * s))
    val dy = if (pressed) 8f else 0f
    drawRoundRect(if (pressed) Hot else Color(0xFFE2E8F0), o(65f, 78f + dy), Size(60f * s, 28f * s), CornerRadius(14f * s))
    txt("BUTTON", 95f * s, 175f * s, 11f * s, ToolInk)

    // board
    drawRoundRect(ToolTeal, o(240f, 50f), Size(140f * s, 140f * s), CornerRadius(10f * s))
    txt("ARDUINO", 310f * s, 112f * s, 15f * s, Color.White)
    txt("UNO", 310f * s, 134f * s, 13f * s, Color.White.copy(alpha = 0.8f))
    txt("D2", 258f * s, 124f * s, 11f * s, Color.White)
    txt("D13", 362f * s, 124f * s, 11f * s, Color.White)
    txt(if (pressed) "HIGH" else "LOW", 140f * s, 100f * s, 11f * s, if (pressed) Orange else ToolMuted)

    // LED
    bulb(o(500f, 120f), 18f * s, pressed)
    txt("D13 LED", 500f * s, 175f * s, 11f * s, ToolInk)
    txt("digitalRead(2) → digitalWrite(13)", 310f * s, 235f * s, 12f * s, ToolMuted)
}

// ---------------------------------------------------------------- 03 potentiometer dimmer

@Composable
internal fun PotentiometerScene(position: Int) {
    val frac by animateFloatAsState(position / 100f, tween(150), label = "pot")
    SceneCanvas { s, t ->
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val c = o(105f, 130f)
        val r = 55f * s
        drawCircle(Color.White, r, c)
        drawArc(WireGrey, 135f, 270f, false, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r), style = Stroke(9f * s, cap = StrokeCap.Round))
        drawArc(Orange, 135f, 270f * frac, false, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r), style = Stroke(9f * s, cap = StrokeCap.Round))
        val ang = rad(135f + 270f * frac)
        line(Dark, c, Offset(c.x + cos(ang) * r * 0.78f, c.y + sin(ang) * r * 0.78f), 6f * s)
        drawCircle(Dark, 9f * s, c)
        txt("10 kΩ POT", 105f * s, 215f * s, 11f * s, ToolInk)

        // PWM waveform scrolling to the left
        val bx = 215f; val bw = 215f; val hi = 85f; val lo = 175f; val period = 56f
        drawRoundRect(Color(0xFFEDF5F2), o(bx, 60f), Size(bw * s, 150f * s), CornerRadius(10f * s))
        val wave = Path()
        var x = 0f
        var first = true
        while (x <= bw - 20f) {
            val ph = (((x + t * 50f) % period) / period)
            val y = if (ph < frac) hi else lo
            if (first) { wave.moveTo((bx + 10f + x) * s, y * s); first = false } else wave.lineTo((bx + 10f + x) * s, y * s)
            x += 1.5f
        }
        drawPath(wave, ToolTeal, style = Stroke(3.5f * s, join = StrokeJoin.Round))
        txt("PWM  D9", (bx + bw / 2f) * s, 80f * s, 11f * s, ToolInk)
        txt("duty ${(frac * 100f).toInt()}%", (bx + bw / 2f) * s, 200f * s, 11f * s, ToolTeal)

        // LED
        line(WireGrey, o(432f, 130f), o(500f, 130f), 4f * s)
        bulb(o(540f, 130f), 20f * s, frac > 0.02f, frac)
        txt("LED", 540f * s, 185f * s, 11f * s, ToolInk)
        txt("${(frac * 100f).toInt()}%", 540f * s, 205f * s, 12f * s, ToolTeal)
    }
}

// ---------------------------------------------------------------- 04 flame

@Composable
internal fun FlameScene(intensity: Int, alarm: Boolean) = SceneCanvas { s, t ->
    fun o(x: Float, y: Float) = Offset(x * s, y * s)
    line(WireGrey, o(20f, 235f), o(600f, 235f), 3f * s)
    if (alarm) drawRect(Hot.copy(alpha = 0.06f + 0.06f * sin(t * 10f)), Offset.Zero, size)
    val k = intensity / 100f
    if (intensity > 0) {
        glow(o(95f, 190f), 70f * s, Orange, 0.4f + k)
        flame(95f, 235f, 30f + 120f * k, 18f + 30f * k, t, s)
        val rays = listOf(o(150f, 170f), o(290f, 140f))
        dotsAlong(rays, (t * 0.7f) % 1f, s, Hot)
        dotsAlong(listOf(o(150f, 190f), o(290f, 150f)), (t * 0.7f + 0.4f) % 1f, s, Hot)
    }
    drawRoundRect(ToolTeal, o(290f, 105f), Size(80f * s, 70f * s), CornerRadius(9f * s))
    drawCircle(Dark, 14f * s, o(318f, 140f))
    drawCircle(Color(0xFF1E293B), 9f * s, o(318f, 140f))
    drawCircle(if (alarm) Hot else Color(0xFF86EFAC), 5f * s, o(352f, 125f))
    txt("IR FLAME SENSOR", 330f * s, 95f * s, 11f * s, ToolInk)
    line(if (alarm) Orange else WireGrey, o(370f, 140f), o(470f, 140f), 4f * s)
    buzzer(o(500f, 140f), s, t, alarm)
    txt("BUZZER", 500f * s, 176f * s, 11f * s, ToolInk)
    bar(190f, 255f, 240f, 12f, s, k, if (alarm) Hot else Orange)
    val tx = (190f + 240f * 0.45f) * s
    line(ToolInk, Offset(tx, 250f * s), Offset(tx, 272f * s), 3f * s)
    txt("threshold 45%", tx, 285f * s, 10f * s, ToolMuted)
}

// ---------------------------------------------------------------- 05 gas

@Composable
internal fun GasScene(gas: Int, threshold: Int, alarm: Boolean) = SceneCanvas { s, t ->
    fun o(x: Float, y: Float) = Offset(x * s, y * s)
    val level = ((gas - 100) / 1900f).coerceIn(0f, 1f)
    if (alarm) drawRect(Hot.copy(alpha = 0.06f + 0.06f * sin(t * 10f)), Offset.Zero, size)
    val n = (level * 40f).toInt()
    for (i in 0 until n) {
        val x = 50f + (i * 37) % 190 + 14f * sin(t * 0.9f + i)
        val y = 225f - ((t * (14f + (i % 5) * 4f) + i * 23f) % 175f)
        drawCircle((if (alarm) Hot else Slate).copy(alpha = 0.35f), (4f + (i % 4)) * s, o(x, y))
    }
    drawRoundRect(ToolTeal, o(300f, 90f), Size(80f * s, 100f * s), CornerRadius(10f * s))
    drawCircle(Color(0xFFCBD5D1), 26f * s, o(340f, 130f))
    drawCircle(Color(0xFF64748B), 20f * s, o(340f, 130f), style = Stroke(3f * s))
    drawCircle(Orange.copy(alpha = 0.5f + 0.2f * sin(t * 3f)), 7f * s, o(340f, 130f))
    txt("MQ-2", 340f * s, 177f * s, 12f * s, Color.White)
    line(if (alarm) Orange else WireGrey, o(380f, 140f), o(480f, 140f), 4f * s)
    buzzer(o(510f, 140f), s, t, alarm)
    txt("BUZZER", 510f * s, 176f * s, 11f * s, ToolInk)
    bar(120f, 245f, 380f, 12f, s, level, if (alarm) Hot else Green)
    val tx = (120f + 380f * ((threshold - 100) / 1900f).coerceIn(0f, 1f)) * s
    line(ToolInk, Offset(tx, 240f * s), Offset(tx, 262f * s), 3f * s)
    txt("setpoint $threshold ppm", tx, 278f * s, 10f * s, ToolMuted)
    txt("$gas ppm", 60f * s, 255f * s, 12f * s, ToolInk)
}

// ---------------------------------------------------------------- 06 tank + pump

@Composable
internal fun TankPumpScene(level: Int, low: Int, high: Int, pumpOn: Boolean) {
    val shown by animateFloatAsState(level / 100f, tween(300), label = "level")
    val spin = rememberSpin(if (pumpOn) 600f else 0f)
    SceneCanvas { s, t ->
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        // reservoir
        drawRoundRect(WaterBlue.copy(alpha = 0.7f), o(20f, 185f), Size(120f * s, 60f * s), CornerRadius(8f * s))
        drawRoundRect(Slate, o(20f, 185f), Size(120f * s, 60f * s), CornerRadius(8f * s), style = Stroke(3f * s))
        txt("SOURCE", 80f * s, 270f * s, 10f * s, ToolMuted)
        val pipe = listOf(o(140f, 215f), o(176f, 215f))
        val pipe2 = listOf(o(224f, 215f), o(320f, 215f), o(320f, 195f), o(380f, 195f))
        val pc = if (pumpOn) WaterBlue else WireGrey
        line(pc, pipe[0], pipe[1], 7f * s)
        for (i in 0 until pipe2.size - 1) line(pc, pipe2[i], pipe2[i + 1], 7f * s)
        if (pumpOn) { dotsAlong(pipe, (t * 0.9f) % 1f, s, Color.White); dotsAlong(pipe2, (t * 0.9f) % 1f, s, Color.White) }
        // pump
        drawCircle(Color.White, 28f * s, o(200f, 215f))
        drawCircle(if (pumpOn) ToolTeal else Slate, 28f * s, o(200f, 215f), style = Stroke(4f * s))
        rotate(spin.angle, o(200f, 215f)) {
            for (i in 0 until 3) rotate(i * 120f, o(200f, 215f)) {
                line(if (pumpOn) ToolTeal else Slate, o(200f, 215f), o(200f, 195f), 6f * s)
            }
        }
        txt(if (pumpOn) "PUMP ON" else "PUMP OFF", 200f * s, 262f * s, 10f * s, if (pumpOn) ToolTeal else ToolMuted)
        // tank
        tank(380f, 30f, 170f, 200f, s, shown, t)
        val ly = (30f + 200f * (1f - low / 100f)) * s
        val hy = (30f + 200f * (1f - high / 100f)) * s
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f * s, 6f * s))
        drawLine(Orange, Offset(380f * s, ly), Offset(550f * s, ly), strokeWidth = 2.5f * s, pathEffect = dash)
        drawLine(Hot, Offset(380f * s, hy), Offset(550f * s, hy), strokeWidth = 2.5f * s, pathEffect = dash)
        txt("ON < $low%", 554f * s, ly + 4f * s, 10f * s, Orange, Paint.Align.LEFT)
        txt("OFF ≥ $high%", 554f * s, hy + 4f * s, 10f * s, Hot, Paint.Align.LEFT)
        txt("$level%", 465f * s, 135f * s, 24f * s, ToolInk)
    }
}

// ---------------------------------------------------------------- 07 smart valve

@Composable
internal fun SmartValveScene(moisture: Int, threshold: Int, valveOpen: Boolean) {
    val handle by animateFloatAsState(if (valveOpen) 0f else 90f, tween(450), label = "valve")
    SceneCanvas { s, t ->
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val m = moisture / 100f
        val pipe = listOf(o(30f, 80f), o(330f, 80f), o(330f, 110f))
        val pc = if (valveOpen) WaterBlue else WireGrey
        for (i in 0 until pipe.size - 1) line(pc, pipe[i], pipe[i + 1], 9f * s)
        if (valveOpen) dotsAlong(pipe, (t * 0.7f) % 1f, s, Color.White)
        // valve body + handle
        drawCircle(Color.White, 20f * s, o(170f, 80f))
        drawCircle(if (valveOpen) ToolTeal else Hot, 20f * s, o(170f, 80f), style = Stroke(4f * s))
        rotate(handle, o(170f, 80f)) { line(Dark, o(140f, 80f), o(200f, 80f), 6f * s) }
        txt(if (valveOpen) "VALVE OPEN" else "VALVE CLOSED", 170f * s, 125f * s, 11f * s, if (valveOpen) ToolTeal else Hot)
        if (valveOpen) for (i in 0 until 6) {
            val y = 118f + ((t * 130f + i * 22f) % 78f)
            drawCircle(WaterBlue, 4f * s, o(330f + (i % 3 - 1) * 10f, y))
        }
        // soil gets darker when wet
        val soil = lerp(Color(0xFFC9A57A), Color(0xFF5A3A22), m)
        drawRect(soil, o(250f, 200f), Size(160f * s, 70f * s))
        // plant
        val h = 18f + 70f * m
        line(Green, o(330f, 200f), o(330f, 200f - h), 5f * s)
        val leaf = Path().apply {
            moveTo(330f * s, (200f - h * 0.6f) * s)
            quadraticBezierTo(375f * s, (200f - h * 0.8f) * s, 372f * s, (200f - h * 0.45f) * s); close()
        }
        drawPath(leaf, Green)
        val leaf2 = Path().apply {
            moveTo(330f * s, (200f - h * 0.8f) * s)
            quadraticBezierTo(285f * s, (200f - h * 1.0f) * s, 288f * s, (200f - h * 0.65f) * s); close()
        }
        drawPath(leaf2, Green)
        bar(440f, 120f, 150f, 12f, s, m, WaterBlue)
        val tx = (440f + 150f * threshold / 100f) * s
        line(ToolInk, Offset(tx, 114f * s), Offset(tx, 138f * s), 3f * s)
        txt("soil moisture $moisture%", 515f * s, 108f * s, 11f * s, ToolInk)
        txt("open < $threshold%", tx, 154f * s, 10f * s, ToolMuted)
    }
}

// ---------------------------------------------------------------- 08 weather station

@Composable
internal fun WeatherScene(temperature: Int, humidity: Int) = SceneCanvas { s, t ->
    fun o(x: Float, y: Float) = Offset(x * s, y * s)
    // thermometer
    val tf = (temperature / 50f).coerceIn(0f, 1f)
    val hotColor = lerp(Color(0xFF3B82F6), Hot, tf)
    drawRoundRect(Color.White, o(60f, 40f), Size(22f * s, 150f * s), CornerRadius(11f * s))
    drawRoundRect(Slate, o(60f, 40f), Size(22f * s, 150f * s), CornerRadius(11f * s), style = Stroke(3f * s))
    drawCircle(hotColor, 17f * s, o(71f, 205f))
    drawRoundRect(hotColor, o(66f, (190f - 140f * tf)), Size(10f * s, (140f * tf + 12f) * s), CornerRadius(5f * s))
    txt("$temperature°C", 71f * s, 246f * s, 13f * s, ToolInk)
    // humidity droplet, filled from the bottom
    val drop = Path().apply {
        moveTo(150f * s, 60f * s)
        cubicTo(195f * s, 115f * s, 192f * s, 170f * s, 150f * s, 190f * s)
        cubicTo(108f * s, 170f * s, 105f * s, 115f * s, 150f * s, 60f * s); close()
    }
    drawPath(drop, Color.White)
    clipPath(drop) {
        val top = 190f - 130f * (humidity / 100f)
        drawRect(WaterBlue, o(100f, top), Size(100f * s, 140f * s))
    }
    drawPath(drop, Slate, style = Stroke(3f * s))
    txt("$humidity%", 150f * s, 246f * s, 13f * s, ToolInk)
    // 16 x 2 LCD
    drawRoundRect(Color(0xFF1E4A38), o(235f, 50f), Size(360f * s, 160f * s), CornerRadius(10f * s))
    val l1 = "Temp: $temperature C".take(16).padEnd(16)
    val l2 = "Humidity: $humidity %".take(16).padEnd(16)
    val cw = 20f
    for (row in 0..1) {
        val text = if (row == 0) l1 else l2
        for (col in 0 until 16) {
            val x = 250f + col * (cw + 1.2f)
            val y = 68f + row * 62f
            drawRoundRect(Color(0xFF9EF3B5).copy(alpha = 0.10f), o(x, y), Size(cw * s, 46f * s), CornerRadius(2f * s))
            if (text[col] != ' ') txt(text[col].toString(), (x + cw / 2f) * s, (y + 34f) * s, 30f * s, Color(0xFF9EF3B5), mono = true)
        }
    }
    txt("DHT22 → ARDUINO → 16×2 LCD", 415f * s, 240f * s, 11f * s, ToolMuted)
}

// ---------------------------------------------------------------- 09 night light

@Composable
internal fun NightLightScene(light: Int, threshold: Int, lampOn: Boolean) = SceneCanvas { s, t ->
    fun o(x: Float, y: Float) = Offset(x * s, y * s)
    val k = light / 100f
    val sky = lerp(Color(0xFF0B1B3A), Color(0xFF8EC9F0), k)
    drawRect(sky, Offset.Zero, Size(size.width, 200f * s))
    if (k < 0.5f) for (i in 0 until 14) {
        val a = (1f - k * 2f) * (0.5f + 0.5f * sin(t * 2f + i))
        drawCircle(Color.White.copy(alpha = a.coerceIn(0f, 1f)), 2f * s, o(30f + i * 41f, 25f + (i * 53) % 90))
    }
    if (light >= threshold) {
        val c = o(95f, 70f)
        glow(c, 50f * s, Warm, 0.5f + k)
        drawCircle(Warm, 26f * s, c)
        for (i in 0 until 10) {
            val a = rad(i * 36f + t * 20f)
            line(Warm, Offset(c.x + cos(a) * 34f * s, c.y + sin(a) * 34f * s), Offset(c.x + cos(a) * 46f * s, c.y + sin(a) * 46f * s), 3f * s)
        }
    } else {
        val c = o(95f, 70f)
        drawCircle(Color(0xFFE2E8F0), 24f * s, c)
        drawCircle(sky, 20f * s, Offset(c.x + 11f * s, c.y - 5f * s))
    }
    drawRect(Color(0xFF2F5D3A), o(0f, 200f), Size(size.width, 80f * s))
    // house
    drawRect(Color(0xFFE5E7EB), o(300f, 130f), Size(150f * s, 80f * s))
    poly(Color(0xFF7C2D12), 1f, o(290f, 130f), o(375f, 85f), o(460f, 130f))
    if (lampOn) glow(o(375f, 170f), 60f * s, Warm, 1f)
    drawRect(if (lampOn) Warm else Color(0xFF334155), o(345f, 150f), Size(60f * s, 40f * s))
    line(Slate, o(375f, 150f), o(375f, 190f), 2f * s)
    // LDR
    drawRoundRect(Color.White, o(500f, 150f), Size(60f * s, 40f * s), CornerRadius(8f * s))
    drawCircle(Color(0xFFCBD5D1), 14f * s, o(530f, 170f))
    drawCircle(Color(0xFFB45309).copy(alpha = 0.4f + 0.5f * k), 9f * s, o(530f, 170f))
    txt("LDR", 530f * s, 208f * s, 11f * s, Color.White)
    txt(if (lampOn) "LIGHT ON" else "LIGHT OFF", 375f * s, 235f * s, 12f * s, Color.White)
    txt("ambient $light%", 95f * s, 245f * s, 11f * s, Color.White)
}

// ---------------------------------------------------------------- 10 traffic light

private class CarPos { var x by mutableStateOf(-70f) }

@Composable
internal fun TrafficScene(index: Int) {
    val car = remember { CarPos() }
    val go by rememberUpdatedState(index == 1)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L && go) {
                    car.x += 140f * (now - last) / 1_000_000_000f
                    if (car.x > 660f) car.x = -80f
                }
                last = now
            }
        }
    }
    SceneCanvas { s, t ->
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        drawRect(Color(0xFF3F4A47), o(0f, 190f), Size(size.width, 70f * s))
        for (i in 0 until 10) drawRect(Color.White, o(10f + i * 66f, 222f), Size(34f * s, 5f * s))
        drawRect(Color.White, o(470f, 190f), Size(8f * s, 70f * s))
        // signal
        line(Slate, o(540f, 150f), o(540f, 190f), 8f * s)
        drawRoundRect(Color(0xFF263238), o(505f, 10f), Size(70f * s, 150f * s), CornerRadius(14f * s))
        val colors = listOf(Color(0xFFE34D4D), Color(0xFFF0BD45), Color(0xFF36A76C))
        val active = when (index) { 0 -> 0; 2 -> 1; else -> 2 }
        for (i in 0..2) {
            val c = o(540f, 42f + i * 44f)
            if (i == active) glow(c, 24f * s, colors[i], 1.4f)
            drawCircle(if (i == active) colors[i] else colors[i].copy(alpha = 0.18f), 17f * s, c)
        }
        // car
        val x = car.x
        drawRoundRect(Color(0xFF2563EB), o(x, 200f), Size(86f * s, 28f * s), CornerRadius(8f * s))
        drawRoundRect(Color(0xFF3B82F6), o(x + 18f, 182f), Size(48f * s, 24f * s), CornerRadius(8f * s))
        drawRect(Color(0xFFBFDBFE), o(x + 24f, 187f), Size(16f * s, 14f * s))
        drawRect(Color(0xFFBFDBFE), o(x + 44f, 187f), Size(16f * s, 14f * s))
        drawCircle(Dark, 9f * s, o(x + 20f, 230f)); drawCircle(Dark, 9f * s, o(x + 66f, 230f))
        txt(listOf("RED · STOP", "GREEN · GO", "YELLOW · PREPARE")[index.coerceIn(0, 2)], 200f * s, 80f * s, 20f * s, ToolInk)
    }
}

// ---------------------------------------------------------------- 11 automatic door

@Composable
internal fun DoorScene(open: Boolean, visitor: Boolean) {
    val door by animateFloatAsState(if (open) 90f else 0f, tween(700), label = "door")
    val vy by animateFloatAsState(if (visitor) 210f else 265f, tween(600), label = "visitor")
    SceneCanvas { s, t ->
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        // wall with doorway between x=250 and x=370
        drawRect(Slate, o(30f, 96f), Size(220f * s, 14f * s))
        drawRect(Slate, o(370f, 96f), Size(220f * s, 14f * s))
        // swing arc
        drawArc(Color(0xFFCBD5D1), -90f, 90f, false, o(250f - 120f, 103f - 120f), Size(240f * s, 240f * s), style = Stroke(2f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * s, 6f * s))))
        // door leaf
        val a = rad(door)
        line(ToolTeal, o(250f, 103f), Offset((250f + 120f * cos(a)) * s, (103f - 120f * sin(a)) * s), 10f * s)
        // servo at hinge
        drawRoundRect(Dark, o(222f, 112f), Size(46f * s, 30f * s), CornerRadius(5f * s))
        txt("SERVO", 245f * s, 158f * s, 10f * s, ToolInk)
        // proximity sensor and beam
        drawRoundRect(Color(0xFF334155), o(425f, 130f), Size(50f * s, 24f * s), CornerRadius(6f * s))
        drawCircle(if (visitor) Hot else Color(0xFF94A3B8), 6f * s, o(450f, 142f))
        if (visitor) waves(o(450f, 158f), s, t, Hot, 90f) else
            drawArc(Color(0xFFCBD5D1), 55f, 70f, false, o(450f - 40f, 158f - 40f), Size(80f * s, 80f * s), style = Stroke(2f * s))
        txt("PROXIMITY", 450f * s, 124f * s, 10f * s, ToolInk)
        // visitor (top-down)
        val vx = 450f
        drawCircle(if (visitor) ToolTeal else Slate, 15f * s, o(vx, vy))
        drawRoundRect(if (visitor) ToolTeal else Slate, o(vx - 24f, vy + 10f), Size(48f * s, 14f * s), CornerRadius(7f * s))
        txt("servo ${door.toInt()}°", 130f * s, 60f * s, 16f * s, ToolInk)
        txt(if (open) "DOOR OPEN" else "DOOR CLOSED", 130f * s, 82f * s, 11f * s, if (open) ToolTeal else ToolMuted)
    }
}

// ---------------------------------------------------------------- 12 tank overflow alarm

@Composable
internal fun TankOverflowScene(level: Int, threshold: Int, alarm: Boolean) {
    val shown by animateFloatAsState(level / 100f, tween(300), label = "level")
    SceneCanvas { s, t ->
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        if (alarm) drawRect(Hot.copy(alpha = 0.05f + 0.06f * sin(t * 10f)), Offset.Zero, size)
        // tap + drips
        line(Slate, o(180f, 5f), o(180f, 40f), 8f * s)
        if (level < 100) for (i in 0 until 3) {
            val y = 44f + ((t * 90f + i * 30f) % 70f)
            drawCircle(WaterBlue, 4f * s, o(180f, y))
        }
        tank(95f, 40f, 170f, 200f, s, shown, t)
        // level probe
        val py = 40f + 200f * (1f - threshold / 100f)
        line(Slate, o(230f, 20f), o(230f, py), 5f * s)
        drawCircle(if (alarm) Hot else Color(0xFF94A3B8), 8f * s, o(230f, py))
        if (alarm) glow(o(230f, py), 16f * s, Hot, 1.2f)
        drawLine(Hot.copy(alpha = 0.7f), o(95f, py), o(265f, py), strokeWidth = 2f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * s, 6f * s)))
        txt("$level%", 180f * s, 150f * s, 24f * s, ToolInk)
        txt("alarm ≥ $threshold%", 180f * s, 262f * s, 11f * s, ToolMuted)
        val wc = listOf(o(265f, py), o(380f, py), o(380f, 140f), o(450f, 140f))
        for (i in 0 until wc.size - 1) line(if (alarm) Orange else WireGrey, wc[i], wc[i + 1], 4f * s)
        if (alarm) dotsAlong(wc, (t * 0.8f) % 1f, s)
        buzzer(o(480f, 140f), s, t, alarm)
        txt("BUZZER", 480f * s, 176f * s, 11f * s, ToolInk)
        txt(if (alarm) "HIGH LEVEL" else "LEVEL OK", 480f * s, 215f * s, 13f * s, if (alarm) Hot else ToolTeal)
    }
}

// ---------------------------------------------------------------- 13 ultrasonic radar

@Composable
internal fun RadarScene(angle: Int, bearing: Int, distance: Int, hit: Boolean) {
    val beam by animateFloatAsState(angle.toFloat(), tween(300), label = "beam")
    SceneCanvas(height = 300f) { s, t ->
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val c = o(310f, 270f)
        val R = 240f * s
        drawArc(Color(0xFF19332F), 180f, 180f, true, Offset(c.x - R, c.y - R), Size(2 * R, 2 * R))
        for (i in 1..4) {
            val r = R * i / 4f
            drawArc(Color(0xFF3F8F7C).copy(alpha = 0.7f), 180f, 180f, false, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r), style = Stroke(1.5f * s))
        }
        for (d in 0..6) {
            val a = rad(180f + d * 30f)
            line(Color(0xFF3F8F7C).copy(alpha = 0.6f), c, Offset(c.x + cos(a) * R, c.y + sin(a) * R), 1.2f * s)
        }
        // servo beam wedge (0 = left, 90 = up, 180 = right)
        val th = 180f + beam
        drawArc(ToolTeal.copy(alpha = 0.35f), th - 8f, 16f, true, Offset(c.x - R, c.y - R), Size(2 * R, 2 * R))
        val ta = rad(th)
        line(Color(0xFF7CE0C4), c, Offset(c.x + cos(ta) * R, c.y + sin(ta) * R), 3f * s)
        // target
        val tb = rad(180f + bearing)
        val tr = R * (distance / 200f)
        val tp = Offset(c.x + cos(tb) * tr, c.y + sin(tb) * tr)
        if (hit) {
            for (i in 0..2) {
                val ph = (t * 1.1f + i / 3f) % 1f
                drawCircle(Warm.copy(alpha = (1f - ph) * 0.8f), (8f + ph * 34f) * s, tp, style = Stroke(2.5f * s))
            }
        }
        drawCircle(if (hit) Warm else Color(0xFF9CA3AF), 9f * s, tp)
        txt("$distance cm", tp.x, tp.y - 16f * s, 11f * s, if (hit) Warm else Color.White)
        drawCircle(Color.White, 10f * s, c)
        txt("servo ${angle}°  ·  target ${bearing}°", 310f * s, 292f * s, 11f * s, Color.White)
    }
}

// ---------------------------------------------------------------- 14 parking assistant

@Composable
internal fun ParkingScene(distance: Int) {
    val danger = distance <= 20
    val caution = distance <= 60
    val zone = if (danger) Hot else if (caution) Orange else Green
    SceneCanvas { s, t ->
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val wallX = 560f
        val scale = 330f / 150f
        // floor zones in front of the wall
        drawRect(Hot.copy(alpha = 0.22f), o(wallX - 20f * scale, 70f), Size(20f * scale * s, 170f * s))
        drawRect(Orange.copy(alpha = 0.2f), o(wallX - 60f * scale, 70f), Size(40f * scale * s, 170f * s))
        drawRect(Green.copy(alpha = 0.14f), o(wallX - 150f * scale, 70f), Size(90f * scale * s, 170f * s))
        // wall
        drawRect(Color(0xFFB45309), o(wallX, 60f), Size(40f * s, 190f * s))
        for (i in 0 until 6) drawLine(Color(0xFF7C2D12), o(wallX, 60f + i * 32f), o(wallX + 40f, 60f + i * 32f), strokeWidth = 2f * s)
        // car, front at (wallX - distance*scale)
        val front = wallX - distance * scale - 6f
        val x = front - 112f
        drawRoundRect(Color(0xFF2563EB), o(x, 120f), Size(112f * s, 64f * s), CornerRadius(14f * s))
        drawRoundRect(Color(0xFFBFDBFE), o(x + 66f, 130f), Size(30f * s, 44f * s), CornerRadius(6f * s))
        drawRoundRect(Color(0xFF1E3A8A), o(x + 14f, 112f), Size(24f * s, 10f * s), CornerRadius(3f * s))
        drawRoundRect(Color(0xFF1E3A8A), o(x + 14f, 182f), Size(24f * s, 10f * s), CornerRadius(3f * s))
        drawRoundRect(Color(0xFF1E3A8A), o(x + 76f, 112f), Size(24f * s, 10f * s), CornerRadius(3f * s))
        drawRoundRect(Color(0xFF1E3A8A), o(x + 76f, 182f), Size(24f * s, 10f * s), CornerRadius(3f * s))
        drawCircle(Dark, 5f * s, o(front, 152f))
        waves(o(front + 8f, 152f), s, t, zone, 0f)
        // beeper indicator
        val rate = if (danger) 99f else if (caution) 4f else 1f
        val on = danger || (t * rate) % 1f < 0.5f
        drawCircle(if (on) zone else zone.copy(alpha = 0.18f), 16f * s, o(60f, 40f))
        txt(if (danger) "STOP" else if (caution) "CAUTION" else "SAFE", 130f * s, 46f * s, 16f * s, zone, Paint.Align.LEFT)
        txt("$distance cm", 300f * s, 262f * s, 15f * s, ToolInk)
    }
}

// ---------------------------------------------------------------- 15 temperature fan

@Composable
internal fun FanScene(temperature: Int, setpoint: Int, pwm: Int) {
    val spin = rememberSpin(pwm / 100f * 900f)
    SceneCanvas { s, t ->
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val tf = ((temperature - 15f) / 30f).coerceIn(0f, 1f)
        val col = lerp(Color(0xFF3B82F6), Hot, tf)
        // thermometer with setpoint mark
        drawRoundRect(Color.White, o(60f, 30f), Size(22f * s, 170f * s), CornerRadius(11f * s))
        drawRoundRect(Slate, o(60f, 30f), Size(22f * s, 170f * s), CornerRadius(11f * s), style = Stroke(3f * s))
        drawCircle(col, 17f * s, o(71f, 215f))
        drawRoundRect(col, o(66f, 200f - 160f * tf), Size(10f * s, (160f * tf + 14f) * s), CornerRadius(5f * s))
        val sy = 200f - 160f * ((setpoint - 15f) / 30f).coerceIn(0f, 1f)
        line(Orange, o(52f, sy), o(94f, sy), 3f * s)
        txt("set $setpoint°", 125f * s, (sy + 4f) * s, 10f * s, Orange, Paint.Align.LEFT)
        txt("$temperature°C", 71f * s, 255f * s, 13f * s, ToolInk)
        // fan
        val c = o(340f, 135f)
        val r = 95f * s
        drawCircle(Color.White, r, c)
        drawCircle(Slate, r, c, style = Stroke(6f * s))
        rotate(spin.angle, c) {
            for (i in 0 until 4) rotate(i * 90f, c) {
                val blade = Path().apply {
                    moveTo(c.x, c.y)
                    quadraticBezierTo(c.x + r * 0.5f, c.y - r * 0.25f, c.x + r * 0.78f, c.y - r * 0.55f)
                    quadraticBezierTo(c.x + r * 0.2f, c.y - r * 0.75f, c.x, c.y); close()
                }
                drawPath(blade, if (pwm > 0) ToolTeal else Slate)
            }
        }
        drawCircle(Dark, 12f * s, c)
        // airflow
        if (pwm > 0) for (i in 0 until 4) {
            val y = 90f + i * 28f
            val ph = (t * (0.4f + pwm / 100f) + i * 0.25f) % 1f
            val x0 = 460f + ph * 120f
            line(WaterBlue.copy(alpha = (1f - ph)), o(x0, y), o(x0 + 34f, y), 4f * s)
        }
        txt("PWM $pwm%", 340f * s, 262f * s, 16f * s, ToolInk)
    }
}

// ---------------------------------------------------------------- 16 line follower

@Composable
internal fun LineFollowerScene(left: Boolean, right: Boolean, leftMotor: Int, rightMotor: Int) {
    val turn by animateFloatAsState(-(rightMotor - leftMotor) * 0.35f, tween(350), label = "turn")
    val travel = rememberSpin((leftMotor + rightMotor) / 2f * 6f)
    SceneCanvas(height = 300f) { s, t ->
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        drawRect(Color(0xFFE9EEE9), Offset.Zero, size)
        drawRect(Color(0xFF252B2A), o(280f, 0f), Size(60f * s, 300f * s))
        // scrolling floor marks show motion
        for (i in 0 until 8) {
            val y = ((i * 45f + travel.angle) % 360f) - 30f
            drawRect(Color(0xFFD0D8D3), o(120f, y), Size(40f * s, 4f * s))
            drawRect(Color(0xFFD0D8D3), o(460f, y), Size(40f * s, 4f * s))
        }
        val c = o(310f, 190f)
        rotate(turn, c) {
            // dark patches under sensors that currently read the line
            if (left) drawRect(Color(0xFF252B2A), o(262f, 98f), Size(26f * s, 26f * s))
            if (right) drawRect(Color(0xFF252B2A), o(332f, 98f), Size(26f * s, 26f * s))
            drawRoundRect(ToolTeal, o(262f, 140f), Size(96f * s, 100f * s), CornerRadius(12f * s))
            drawRoundRect(Dark, o(248f, 156f), Size(14f * s, 68f * s), CornerRadius(4f * s))
            drawRoundRect(Dark, o(358f, 156f), Size(14f * s, 68f * s), CornerRadius(4f * s))
            line(Color(0xFF94A3B8), o(275f, 140f), o(275f, 112f), 4f * s)
            line(Color(0xFF94A3B8), o(345f, 140f), o(345f, 112f), 4f * s)
            drawCircle(if (left) Hot else Color.White, 9f * s, o(275f, 111f))
            drawCircle(if (right) Hot else Color.White, 9f * s, o(345f, 111f))
            drawCircle(Slate, 9f * s, o(275f, 111f), style = Stroke(2f * s))
            drawCircle(Slate, 9f * s, o(345f, 111f), style = Stroke(2f * s))
            txt("ARDUINO", 310f * s, 195f * s, 11f * s, Color.White)
        }
        txt("L motor $leftMotor%", 130f * s, 265f * s, 12f * s, ToolInk)
        txt("R motor $rightMotor%", 490f * s, 265f * s, 12f * s, ToolInk)
        bar(70f, 275f, 120f, 8f, s, leftMotor / 100f, ToolTeal)
        bar(430f, 275f, 120f, 8f, s, rightMotor / 100f, ToolTeal)
    }
}

// ---------------------------------------------------------------- 17 stepper

@Composable
internal fun StepperScene(position: Int, target: Int, mode: Int) {
    val shown by animateFloatAsState(position.toFloat(), tween(900), label = "stepper")
    SceneCanvas(height = 300f) { s, t ->
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val c = o(230f, 145f)
        val r = 105f * s
        drawCircle(Color.White, r, c)
        drawCircle(Slate, r, c, style = Stroke(5f * s))
        // degree ticks
        for (d in 0 until 36) {
            val a = rad(d * 10f - 90f)
            val len = if (d % 9 == 0) 16f else 8f
            line(WireGrey, Offset(c.x + cos(a) * (r - len * s), c.y + sin(a) * (r - len * s)), Offset(c.x + cos(a) * r, c.y + sin(a) * r), 2f * s)
        }
        // coil blocks light in sequence as the shaft turns
        val stepAngle = 1.8f / mode
        val active = (((shown / stepAngle).toInt() % 4) + 4) % 4
        for (i in 0 until 4) {
            val a = rad(i * 90f - 45f)
            val cc = Offset(c.x + cos(a) * (r + 30f * s), c.y + sin(a) * (r + 30f * s))
            drawRoundRect(if (i == active) Orange else Color(0xFFCBD5D1), Offset(cc.x - 20f * s, cc.y - 14f * s), Size(40f * s, 28f * s), CornerRadius(5f * s))
            txt("C${i + 1}", cc.x, cc.y + 4f * s, 11f * s, if (i == active) Color.White else Slate)
        }
        // target marker
        val ta = rad(target - 90f)
        poly(Hot, 1f, Offset(c.x + cos(ta) * (r + 2f * s), c.y + sin(ta) * (r + 2f * s)),
            Offset(c.x + cos(ta + 0.09f) * (r - 18f * s), c.y + sin(ta + 0.09f) * (r - 18f * s)),
            Offset(c.x + cos(ta - 0.09f) * (r - 18f * s), c.y + sin(ta - 0.09f) * (r - 18f * s)))
        // rotor
        rotate(shown, c) {
            drawCircle(ToolTeal, 58f * s, c)
            for (i in 0 until 8) rotate(i * 45f, c) { drawRect(Color.White.copy(alpha = 0.5f), Offset(c.x - 3f * s, c.y - 56f * s), Size(6f * s, 18f * s)) }
            line(Color.White, c, Offset(c.x, c.y - 52f * s), 6f * s)
        }
        drawCircle(Dark, 10f * s, c)
        val pulses = (abs(target - position) / 360f * 200f * mode).toInt()
        txt("shaft ${shown.toInt()}°", 500f * s, 110f * s, 18f * s, ToolInk)
        txt("target ${target}°", 500f * s, 140f * s, 14f * s, Hot)
        txt("step ${"%.2f".format(stepAngle)}°", 500f * s, 175f * s, 13f * s, ToolMuted)
        txt("$pulses pulses", 500f * s, 200f * s, 13f * s, ToolTeal)
    }
}

// ---------------------------------------------------------------- 18 infrared remote

private val irKeys = listOf("POWER", "UP", "MODE", "LEFT", "OK", "RIGHT", "DOWN")

@Composable
internal fun IrRemoteScene(command: String, code: String) = SceneCanvas(height = 300f) { s, t ->
    fun o(x: Float, y: Float) = Offset(x * s, y * s)
    val sending = command.isNotEmpty()
    // remote body
    drawRoundRect(Color(0xFF263238), o(40f, 30f), Size(110f * s, 220f * s), CornerRadius(18f * s))
    drawCircle(if (sending && (t * 6f) % 1f < 0.6f) Hot else Color(0xFF455A64), 6f * s, o(95f, 44f))
    val pos = listOf(o(95f, 75f), o(95f, 105f), o(95f, 135f), o(65f, 165f), o(95f, 165f), o(125f, 165f), o(95f, 195f))
    irKeys.forEachIndexed { i, k ->
        val pressed = k == command
        drawCircle(if (pressed) Orange else Color(0xFF546E7A), 12f * s, pos[i])
        txt(k.take(2), pos[i].x, pos[i].y + 4f * s, 9f * s, Color.White)
    }
    // IR waves
    if (sending) {
        for (i in 0..3) {
            val ph = (t * 1.1f + i / 4f) % 1f
            val r = (20f + ph * 260f) * s
            drawArc(Hot.copy(alpha = (1f - ph) * 0.8f), -12f, 44f, false, Offset(95f * s - r, 44f * s - r), Size(2 * r, 2 * r), style = Stroke(3f * s))
        }
    }
    // receiver
    drawRoundRect(ToolTeal, o(460f, 80f), Size(100f * s, 90f * s), CornerRadius(12f * s))
    drawCircle(Color(0xFF1E293B), 18f * s, o(510f, 118f))
    drawCircle(if (sending) Hot.copy(alpha = 0.7f) else Color(0xFF334155), 9f * s, o(510f, 118f))
    txt("IR RECEIVER", 510f * s, 70f * s, 11f * s, ToolInk)
    txt(if (sending) "DECODED" else "WAITING", 510f * s, 195f * s, 12f * s, if (sending) ToolTeal else ToolMuted)
    // pulse train from the code, scrolling
    val bits = code.removePrefix("0x").mapNotNull { it.digitToIntOrNull(16) }.flatMap { d -> (3 downTo 0).map { (d shr it) and 1 } }
    drawRoundRect(Color(0xFFEDF5F2), o(190f, 215f), Size(390f * s, 70f * s), CornerRadius(10f * s))
    if (sending && bits.isNotEmpty()) {
        val p = Path()
        var x = 200f - ((t * 60f) % 36f)
        var idx = 0
        var first = true
        while (x < 570f) {
            val bit = bits[idx % bits.size]
            val w = if (bit == 1) 20f else 9f
            val pts = listOf(x to 270f, x to 232f, (x + w) to 232f, (x + w) to 270f, (x + w + 9f) to 270f)
            for (pt in pts) { if (first) { p.moveTo(pt.first * s, pt.second * s); first = false } else p.lineTo(pt.first * s, pt.second * s) }
            x += w + 9f
            idx++
        }
        drawPath(p, ToolTeal, style = Stroke(2.5f * s, join = StrokeJoin.Round))
        txt(code, 385f * s, 226f * s, 10f * s, ToolMuted, mono = true)
    } else txt("no signal", 385f * s, 255f * s, 11f * s, ToolMuted)
}

// ---------------------------------------------------------------- 19 battery monitor

@Composable
internal fun BatteryScene(volts: Float, amps: Float, divider: Float, adc: Int, percent: Int, low: Boolean, warning: Boolean) = SceneCanvas(height = 300f) { s, t ->
    fun o(x: Float, y: Float) = Offset(x * s, y * s)
    val col = if (warning) Hot else Green
    // battery
    drawRoundRect(Color(0xFF263238), o(40f, 55f), Size(100f * s, 190f * s), CornerRadius(12f * s))
    drawRoundRect(Color(0xFF263238), o(72f, 40f), Size(36f * s, 16f * s), CornerRadius(4f * s))
    val seg = (percent / 20f).toInt().coerceIn(0, 5) + if (percent % 20 > 0 && percent < 100) 1 else 0
    for (i in 0 until 5) {
        val y = 218f - i * 34f
        drawRoundRect(if (i < seg) col else Color(0xFF455A64), o(52f, y), Size(76f * s, 26f * s), CornerRadius(5f * s))
    }
    txt("${"%.1f".format(volts)} V", 90f * s, 268f * s, 16f * s, ToolInk)
    txt("+", 125f * s, 38f * s, 16f * s, ToolInk)
    // divider: R1 over node over R2 to ground
    val loop = listOf(o(90f, 40f), o(90f, 20f), o(300f, 20f), o(300f, 50f))
    val sp = (amps / 5f).coerceIn(0.1f, 1f)
    line(Orange, loop[0], loop[1], 4f * s); line(Orange, loop[1], loop[2], 4f * s); line(Orange, loop[2], loop[3], 4f * s)
    line(WireGrey, o(300f, 105f), o(300f, 140f), 4f * s); line(WireGrey, o(300f, 195f), o(300f, 235f), 4f * s)
    dotsAlong(loop, (t * sp) % 1f, s)
    for ((cy, label) in listOf(78f to "R1 (20k)", 168f to "R2 (10k)")) {
        drawRoundRect(Color.White, o(286f, cy - 28f), Size(28f * s, 56f * s), CornerRadius(6f * s))
        drawRoundRect(ToolTeal, o(286f, cy - 28f), Size(28f * s, 56f * s), CornerRadius(6f * s), style = Stroke(2.5f * s))
        txt(label, 345f * s, (cy + 4f) * s, 11f * s, ToolMuted)
    }
    line(WireGrey, o(300f, 140f), o(420f, 140f), 4f * s)
    drawCircle(ToolTeal, 6f * s, o(300f, 140f))
    for (i in 0..2) drawLine(Slate, o(284f + i * 6f, 238f + i * 5f), o(316f - i * 6f, 238f + i * 5f), strokeWidth = 3f * s)
    // Arduino input
    drawRoundRect(ToolTeal, o(420f, 90f), Size(160f * s, 100f * s), CornerRadius(10f * s))
    txt("ARDUINO A0", 500f * s, 118f * s, 12f * s, Color.White)
    txt("${"%.2f".format(divider)} V", 500f * s, 148f * s, 18f * s, Color.White)
    txt("ADC $adc / 1023", 500f * s, 172f * s, 12f * s, Color.White.copy(alpha = 0.85f))
    txt(if (low) "LOW VOLTAGE" else if (warning) "FALLING" else "NORMAL", 500f * s, 225f * s, 14f * s, if (warning) Hot else ToolTeal)
    txt("$percent% est.", 500f * s, 248f * s, 11f * s, ToolMuted)
}

// ---------------------------------------------------------------- 20 encoder

@Composable
internal fun EncoderScene(rpm: Int, ppr: Int, hz: Float) {
    val spin = rememberSpin(rpm / 300f * 540f)
    SceneCanvas(height = 300f) { s, t ->
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val c = o(150f, 150f)
        val r = 100f * s
        drawCircle(Color(0xFF263238), r, c)
        val slots = min(ppr, 60)
        rotate(spin.angle, c) {
            for (i in 0 until slots) rotate(i * 360f / slots, c) {
                drawRect(Color(0xFFEDF5F2), Offset(c.x - 3f * s, c.y - r + 8f * s), Size(6f * s, 24f * s))
            }
        }
        drawCircle(Color(0xFF455A64), 26f * s, c)
        drawCircle(Dark, 8f * s, c)
        // optical fork at the top
        drawRoundRect(ToolTeal, o(128f, 28f), Size(44f * s, 30f * s), CornerRadius(5f * s))
        drawCircle(if (rpm > 0) Hot else Color(0xFF94A3B8), 5f * s, o(150f, 43f))
        txt("PHOTO-INTERRUPTER", 150f * s, 20f * s, 10f * s, ToolInk)
        txt("$ppr slots", 150f * s, 272f * s, 11f * s, ToolMuted)
        // output waveform
        drawRoundRect(Color(0xFFEDF5F2), o(300f, 70f), Size(290f * s, 120f * s), CornerRadius(10f * s))
        if (rpm > 0) {
            val period = (600f / (hz + 1f)).coerceIn(12f, 120f)
            val p = Path()
            var x = 0f
            var first = true
            while (x <= 270f) {
                val y = if (((x + t * 90f) % period) < period / 2f) 90f else 165f
                if (first) { p.moveTo((310f + x) * s, y * s); first = false } else p.lineTo((310f + x) * s, y * s)
                x += 1.5f
            }
            drawPath(p, ToolTeal, style = Stroke(3.5f * s, join = StrokeJoin.Round))
        } else line(WireGrey, o(310f, 165f), o(580f, 165f), 3f * s)
        txt("sensor output", 445f * s, 88f * s, 11f * s, ToolInk)
        txt("${"%.1f".format(hz)} Hz  ·  $rpm RPM", 445f * s, 220f * s, 15f * s, ToolTeal)
    }
}
