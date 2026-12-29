package ng.eazylife.app

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/*
 * Live, animated experiments for Modules 02–05 (component polarity, Ohm's law,
 * LED resistor selection, diode direction). Each one draws the circuit on a Canvas,
 * animates conventional current, and updates readings as the controls change.
 */

private val Amber = Color(0xFFFACC15)
private val WireGrey = Color(0xFFB8C4C1)
private val LiveOrange = Color(0xFFF59E0B)
private val BlockRed = Color(0xFFDC2626)
private val PartGrey = Color(0xFF475569)

private enum class DiodeState(val label: String) { FORWARD("Forward"), REVERSE("Reverse"), OPEN("Open") }
private enum class OhmMode(val label: String) { SINGLE("Single resistor"), SERIES("Series"), PARALLEL("Parallel") }

private data class OhmCalc(val totalR: Float, val totalMa: Float, val i1Ma: Float, val i2Ma: Float)

private fun f1(x: Float) = String.format(Locale.US, "%.1f", x)
private fun f2(x: Float) = String.format(Locale.US, "%.2f", x)
private fun f3(x: Float) = String.format(Locale.US, "%.3f", x)
private fun snap(v: Float, step: Float) = (v / step).roundToInt() * step

// ---------------------------------------------------------------- animation helpers

private class FlowAnimator {
    val phases = FloatArray(8)
    var tick by mutableStateOf(0L)
}

@Composable
private fun rememberFlowAnimator(speeds: List<Float>): FlowAnimator {
    val anim = remember { FlowAnimator() }
    val current by rememberUpdatedState(speeds)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = (now - last) / 1_000_000_000f
                    current.forEachIndexed { i, v ->
                        if (i < anim.phases.size) anim.phases[i] = (anim.phases[i] + v * dt) % 1f
                    }
                    anim.tick = now
                }
                last = now
            }
        }
    }
    return anim
}

/** Speed in cycles per second for a given current. Zero current means no motion. */
private fun flowSpeed(currentMa: Float): Float =
    if (currentMa <= 0.0001f) 0f else (currentMa / 30f).coerceIn(0.08f, 1.0f)

private fun DrawScope.flowDots(points: List<Offset>, phase: Float, s: Float, color: Color = LiveOrange) {
    if (points.size < 2) return
    val lens = (0 until points.size - 1).map { (points[it + 1] - points[it]).getDistance() }
    val total = lens.sum()
    if (total <= 0f) return
    val n = max(2, (total / (34f * s)).toInt())
    for (i in 0 until n) {
        var d = ((i.toFloat() / n + phase) % 1f) * total
        var seg = 0
        while (seg < lens.size - 1 && d > lens[seg]) {
            d -= lens[seg]; seg++
        }
        val t = if (lens[seg] > 0f) d / lens[seg] else 0f
        val p = points[seg] + (points[seg + 1] - points[seg]) * t
        drawCircle(color, 4.5f * s, p)
    }
}

private fun DrawScope.label(text: String, x: Float, y: Float, px: Float, color: Color = ToolMuted) {
    val paint = Paint().apply {
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        textSize = px
        this.color = color.toArgb()
        typeface = Typeface.DEFAULT_BOLD
    }
    drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
}

private fun poly(s: Float, vararg xy: Float): List<Offset> =
    (0 until xy.size / 2).map { Offset(xy[it * 2] * s, xy[it * 2 + 1] * s) }

private fun DrawScope.wire(points: List<Offset>, color: Color, width: Float) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
    }
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.battery(s: Float, x: Float, text: String) {
    drawLine(ToolInk, Offset((x - 15f) * s, 108f * s), Offset((x + 15f) * s, 108f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
    drawLine(ToolInk, Offset((x - 9f) * s, 142f * s), Offset((x + 9f) * s, 142f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
    label("+", (x + 28f) * s, 113f * s, 14f * s, ToolInk)
    label("−", (x + 28f) * s, 152f * s, 14f * s, ToolInk)
    label(text, x * s, 172f * s, 11f * s)
}

private fun DrawScope.resistorH(s: Float, cx: Float, cy: Float, text: String) {
    drawRoundRect(Color.White, Offset((cx - 40f) * s, (cy - 14f) * s), Size(80f * s, 28f * s), CornerRadius(6f * s))
    drawRoundRect(ToolTeal, Offset((cx - 40f) * s, (cy - 14f) * s), Size(80f * s, 28f * s), CornerRadius(6f * s), style = Stroke(2.5f * s))
    val zig = Path().apply {
        moveTo((cx - 32f) * s, cy * s)
        val ys = listOf(-9f, 9f, -9f, 9f, -9f, 9f, -9f, 0f)
        ys.forEachIndexed { i, dy -> lineTo((cx - 32f + (i + 1) * 8f) * s, (cy + dy) * s) }
    }
    drawPath(zig, ToolTeal, style = Stroke(2.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    label(text, cx * s, (cy - 22f) * s, 11f * s)
}

private fun DrawScope.resistorV(s: Float, cx: Float, cy: Float, text: String) {
    drawRoundRect(Color.White, Offset((cx - 14f) * s, (cy - 40f) * s), Size(28f * s, 80f * s), CornerRadius(6f * s))
    drawRoundRect(ToolTeal, Offset((cx - 14f) * s, (cy - 40f) * s), Size(28f * s, 80f * s), CornerRadius(6f * s), style = Stroke(2.5f * s))
    val zig = Path().apply {
        moveTo(cx * s, (cy - 32f) * s)
        val xs = listOf(-9f, 9f, -9f, 9f, -9f, 9f, -9f, 0f)
        xs.forEachIndexed { i, dx -> lineTo((cx + dx) * s, (cy - 32f + (i + 1) * 8f) * s) }
    }
    drawPath(zig, ToolTeal, style = Stroke(2.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    label(text, (cx + 34f) * s, (cy + 4f) * s, 11f * s)
}

/** Vertical diode in the right-hand gap (y 108..142). Anode on top when pointsDown. */
private fun DrawScope.diodeSymbol(s: Float, cx: Float, pointsDown: Boolean, color: Color) {
    val top = 112f
    val bot = 138f
    val tri = Path().apply {
        if (pointsDown) {
            moveTo((cx - 16f) * s, top * s); lineTo((cx + 16f) * s, top * s); lineTo(cx * s, bot * s)
        } else {
            moveTo((cx - 16f) * s, bot * s); lineTo((cx + 16f) * s, bot * s); lineTo(cx * s, top * s)
        }
        close()
    }
    drawPath(tri, Color.White)
    drawPath(tri, color, style = Stroke(3f * s, join = StrokeJoin.Round))
    val barY = if (pointsDown) bot else top
    drawLine(color, Offset((cx - 18f) * s, barY * s), Offset((cx + 18f) * s, barY * s), strokeWidth = 3.5f * s, cap = StrokeCap.Round)
    drawLine(color, Offset(cx * s, 108f * s), Offset(cx * s, top * s), strokeWidth = 3f * s)
    drawLine(color, Offset(cx * s, bot * s), Offset(cx * s, 142f * s), strokeWidth = 3f * s)
}

// ---------------------------------------------------------------- shared UI bits

@Composable
private fun ExpSlider(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, step: Float, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Brand.ink, fontSize = 13.sp)
            Text(valueText, color = Brand.teal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = value, onValueChange = { onChange(snap(it, step)) }, valueRange = range)
    }
}

@Composable
private fun DiodeStateChips(state: DiodeState, onSelect: (DiodeState) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        DiodeState.values().forEach { option ->
            FilterChip(selected = state == option, onClick = { onSelect(option) }, label = { Text(option.label) })
        }
    }
}

@Composable
private fun TileRow(vararg items: Pair<String, String>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (label, value) -> ResultTile(label, value, Modifier.weight(1f)) }
    }
}

// ---------------------------------------------------------------- LED / diode loop canvas

@Composable
private fun LedDiodeLoop(
    supplyText: String,
    resistorText: String,
    state: DiodeState,
    isLed: Boolean,
    brightness: Float,
    currentMa: Float
) {
    val anim = rememberFlowAnimator(listOf(if (state == DiodeState.FORWARD) flowSpeed(currentMa) else 0f))
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 230f)) {
        @Suppress("UNUSED_VARIABLE") val frame = anim.tick
        val s = size.width / 620f
        val w = 4f * s
        val conducting = state == DiodeState.FORWARD && currentMa > 0f
        val base = if (conducting) LiveOrange else WireGrey

        // top wire (with a break when open)
        if (state == DiodeState.OPEN) {
            wire(poly(s, 70f, 108f, 70f, 48f, 395f, 48f), base, w)
            wire(poly(s, 445f, 48f, 540f, 48f, 540f, 108f), base, w)
            drawLine(PartGrey, Offset(395f * s, 48f * s), Offset(430f * s, 26f * s), strokeWidth = 4f * s, cap = StrokeCap.Round)
            label("OPEN", 420f * s, 72f * s, 11f * s, BlockRed)
        } else {
            wire(poly(s, 70f, 108f, 70f, 48f, 540f, 48f, 540f, 108f), base, w)
        }
        wire(poly(s, 540f, 142f, 540f, 190f, 70f, 190f, 70f, 142f), base, w)

        battery(s, 70f, supplyText)
        resistorH(s, 300f, 48f, resistorText)

        // diode / LED on the right, anode at the top for a forward connection
        val partColor = when {
            state == DiodeState.REVERSE -> BlockRed
            isLed -> ToolTeal
            else -> PartGrey
        }
        if (isLed && state == DiodeState.FORWARD) {
            drawCircle(Amber.copy(alpha = (0.05f + brightness * 0.7f) * 0.8f), 40f * s, Offset(540f * s, 125f * s))
        }
        diodeSymbol(s, 540f, state != DiodeState.REVERSE, partColor)
        if (isLed) {
            val rayAlpha = if (state == DiodeState.FORWARD) brightness.coerceIn(0.15f, 1f) else 0.15f
            val ray = Amber.copy(alpha = rayAlpha)
            drawLine(ray, Offset(560f * s, 108f * s), Offset(576f * s, 96f * s), strokeWidth = 3f * s, cap = StrokeCap.Round)
            drawLine(ray, Offset(568f * s, 122f * s), Offset(586f * s, 114f * s), strokeWidth = 3f * s, cap = StrokeCap.Round)
        }
        label(if (isLed) "LED" else "DIODE", 540f * s, 215f * s, 11f * s)
        if (state == DiodeState.REVERSE) label("BLOCKING", 540f * s, 172f * s, 11f * s, BlockRed)

        if (state == DiodeState.FORWARD && conducting) {
            flowDots(poly(s, 70f, 108f, 70f, 48f, 540f, 48f, 540f, 190f, 70f, 190f, 70f, 142f), anim.phases[0], s)
        }
    }
}

// ---------------------------------------------------------------- Module 02: polarity

@Composable
internal fun ColumnScope.ComponentPolarityExperiment() {
    var state by remember { mutableStateOf(DiodeState.FORWARD) }
    DiodeStateChips(state) { state = it }
    // Simplified: 5 V supply, 330 Ω resistor, 2 V LED -> about 9 mA.
    val currentMa = if (state == DiodeState.FORWARD) 9.1f else 0f
    LedDiodeLoop("5 V", "330 Ω", state, isLed = true, brightness = if (state == DiodeState.FORWARD) 0.45f else 0f, currentMa = currentMa)
    TileRow(
        "LED state" to if (state == DiodeState.FORWARD) "Lit" else "Off",
        "Path for current" to when (state) {
            DiodeState.FORWARD -> "Complete"
            DiodeState.REVERSE -> "Blocked"
            DiodeState.OPEN -> "Broken"
        }
    )
    Text(
        when (state) {
            DiodeState.FORWARD -> "LED forward-biased: current can flow in a correctly designed low-voltage circuit, so the LED can emit light."
            DiodeState.REVERSE -> "LED reverse-biased: normal current is blocked. Do not apply a voltage that exceeds the LED's reverse rating."
            DiodeState.OPEN -> "Open circuit: one lead is disconnected, so there is no complete path for current."
        },
        color = Brand.ink, fontSize = 13.sp, lineHeight = 19.sp
    )
    Text("How to spot polarity on real parts", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    PolarityGlyphs()
    HintText("Typical markings only. Always confirm with the part's datasheet.")
}

@Composable
private fun PolarityGlyphs() {
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 200f)) {
        val s = size.width / 620f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)

        // LED: dome with a long (anode) and a short (cathode) leg
        drawCircle(Amber.copy(alpha = 0.55f), 26f * s, o(105f, 70f))
        drawCircle(ToolTeal, 26f * s, o(105f, 70f), style = Stroke(3f * s))
        drawLine(PartGrey, o(95f, 92f), o(95f, 150f), strokeWidth = 4f * s, cap = StrokeCap.Round)
        drawLine(PartGrey, o(115f, 92f), o(115f, 128f), strokeWidth = 4f * s, cap = StrokeCap.Round)
        label("+", 95f * s, 168f * s, 14f * s, ToolInk)
        label("LED", 105f * s, 28f * s, 12f * s, ToolInk)
        label("longer leg = anode (+)", 105f * s, 188f * s, 10f * s)

        // axial diode: body with a band at the cathode end
        drawLine(PartGrey, o(215f, 82f), o(245f, 82f), strokeWidth = 4f * s, cap = StrokeCap.Round)
        drawRoundRect(Color(0xFF222B2A), o(245f, 64f), Size(80f * s, 36f * s), CornerRadius(6f * s))
        drawRect(Color(0xFFE5E7EB), o(303f, 64f), Size(12f * s, 36f * s))
        drawLine(PartGrey, o(325f, 82f), o(355f, 82f), strokeWidth = 4f * s, cap = StrokeCap.Round)
        label("DIODE", 285f * s, 28f * s, 12f * s, ToolInk)
        label("K", 309f * s, 124f * s, 14f * s, ToolInk)
        label("band = cathode (−)", 285f * s, 188f * s, 10f * s)

        // electrolytic capacitor: can with a stripe on the negative side
        drawRoundRect(Color(0xFF1E3A8A), o(450f, 40f), Size(54f * s, 80f * s), CornerRadius(8f * s))
        drawRect(Color(0xFFE5E7EB), o(450f, 40f), Size(14f * s, 80f * s))
        label("−", 457f * s, 86f * s, 14f * s, Color(0xFF1E3A8A))
        drawLine(PartGrey, o(465f, 120f), o(465f, 150f), strokeWidth = 4f * s, cap = StrokeCap.Round)
        drawLine(PartGrey, o(489f, 120f), o(489f, 150f), strokeWidth = 4f * s, cap = StrokeCap.Round)
        label("ELECTROLYTIC", 477f * s, 28f * s, 12f * s, ToolInk)
        label("stripe = negative (−)", 477f * s, 188f * s, 10f * s)
    }
}

// ---------------------------------------------------------------- Module 03: Ohm's law

@Composable
internal fun ColumnScope.OhmsLawExperiment() {
    var mode by remember { mutableStateOf(OhmMode.SINGLE) }
    var voltage by remember { mutableStateOf(9f) }
    var r1 by remember { mutableStateOf(1000f) }
    var r2 by remember { mutableStateOf(2200f) }

    val calc = when (mode) {
        OhmMode.SINGLE -> {
            val i = voltage / r1 * 1000f
            OhmCalc(r1, i, i, 0f)
        }
        OhmMode.SERIES -> {
            val rt = r1 + r2
            val i = voltage / rt * 1000f
            OhmCalc(rt, i, i, i)
        }
        OhmMode.PARALLEL -> {
            val a = voltage / r1 * 1000f
            val b = voltage / r2 * 1000f
            OhmCalc(r1 * r2 / (r1 + r2), a + b, a, b)
        }
    }
    val totalR = calc.totalR
    val totalMa = calc.totalMa
    val i1Ma = calc.i1Ma
    val i2Ma = calc.i2Ma

    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        OhmMode.values().forEach { m ->
            FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label, fontSize = 11.sp) })
        }
    }
    OhmCircuit(mode, f1(voltage), formatOhms(r1.toDouble()), formatOhms(r2.toDouble()), totalMa, i1Ma, i2Ma)

    ExpSlider("Supply voltage", "${f1(voltage)} V", voltage, 1f..12f, 0.5f) { voltage = it }
    ExpSlider("Resistor R1", formatOhms(r1.toDouble()), r1, 100f..5000f, 50f) { r1 = it }
    if (mode != OhmMode.SINGLE) ExpSlider("Resistor R2", formatOhms(r2.toDouble()), r2, 100f..5000f, 50f) { r2 = it }

    TileRow(
        "Total resistance" to formatOhms(totalR.toDouble()),
        "Total current" to formatAmps(totalMa / 1000.0),
        "Power" to "${f3(voltage * totalMa / 1000f)} W"
    )
    when (mode) {
        OhmMode.SINGLE -> HintText("I = V ÷ R = ${f1(voltage)} V ÷ ${formatOhms(r1.toDouble())} = ${formatAmps(totalMa / 1000.0)}")
        OhmMode.SERIES -> {
            val v1 = totalMa / 1000f * r1
            val v2 = totalMa / 1000f * r2
            TileRow("Across R1" to "${f2(v1)} V", "Across R2" to "${f2(v2)} V")
            HintText("Series: the same current flows through both resistors and the supply voltage is shared. Rtotal = R1 + R2, so I = ${f1(voltage)} V ÷ ${formatOhms(totalR.toDouble())}.")
        }
        OhmMode.PARALLEL -> {
            TileRow("Through R1" to formatAmps(i1Ma / 1000.0), "Through R2" to formatAmps(i2Ma / 1000.0))
            HintText("Parallel: each branch has the full ${f1(voltage)} V, and the branch currents add. The total resistance is always lower than the smaller resistor.")
        }
    }
    HintText("Moving dots show conventional current. They move faster when current is higher. Ideal resistor model; real parts have tolerance and limits.")
    TextButton(onClick = { mode = OhmMode.SINGLE; voltage = 9f; r1 = 1000f; r2 = 2200f }) { Text("Reset experiment") }
}

@Composable
private fun OhmCircuit(mode: OhmMode, supply: String, r1Text: String, r2Text: String, totalMa: Float, i1Ma: Float, i2Ma: Float) {
    val speeds = when (mode) {
        OhmMode.PARALLEL -> listOf(flowSpeed(totalMa), flowSpeed(i2Ma), flowSpeed(i1Ma), flowSpeed(i2Ma), flowSpeed(totalMa))
        else -> listOf(flowSpeed(totalMa))
    }
    val anim = rememberFlowAnimator(speeds)
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 230f)) {
        @Suppress("UNUSED_VARIABLE") val frame = anim.tick
        val s = size.width / 620f
        val w = 4f * s
        val live = if (totalMa > 0f) LiveOrange else WireGrey

        when (mode) {
            OhmMode.SINGLE -> {
                wire(poly(s, 70f, 108f, 70f, 48f, 520f, 48f, 520f, 190f, 70f, 190f, 70f, 142f), live, w)
                battery(s, 70f, "$supply V")
                resistorH(s, 295f, 48f, r1Text)
                flowDots(poly(s, 70f, 108f, 70f, 48f, 520f, 48f, 520f, 190f, 70f, 190f, 70f, 142f), anim.phases[0], s)
            }
            OhmMode.SERIES -> {
                wire(poly(s, 70f, 108f, 70f, 48f, 520f, 48f, 520f, 190f, 70f, 190f, 70f, 142f), live, w)
                battery(s, 70f, "$supply V")
                resistorH(s, 210f, 48f, r1Text)
                resistorH(s, 390f, 48f, r2Text)
                flowDots(poly(s, 70f, 108f, 70f, 48f, 520f, 48f, 520f, 190f, 70f, 190f, 70f, 142f), anim.phases[0], s)
            }
            OhmMode.PARALLEL -> {
                wire(poly(s, 70f, 108f, 70f, 48f, 430f, 48f), live, w)
                wire(poly(s, 70f, 142f, 70f, 190f, 430f, 190f), live, w)
                wire(poly(s, 270f, 48f, 270f, 190f), live, w)
                wire(poly(s, 430f, 48f, 430f, 190f), live, w)
                battery(s, 70f, "$supply V")
                resistorV(s, 270f, 119f, r1Text)
                resistorV(s, 430f, 119f, r2Text)
                flowDots(poly(s, 70f, 108f, 70f, 48f, 270f, 48f), anim.phases[0], s)
                flowDots(poly(s, 270f, 48f, 430f, 48f), anim.phases[1], s)
                flowDots(poly(s, 270f, 48f, 270f, 190f), anim.phases[2], s)
                flowDots(poly(s, 430f, 48f, 430f, 190f), anim.phases[3], s)
                flowDots(poly(s, 430f, 190f, 270f, 190f), anim.phases[1], s)
                flowDots(poly(s, 270f, 190f, 70f, 190f, 70f, 142f), anim.phases[4], s)
            }
        }
    }
}

// ---------------------------------------------------------------- Module 04: LED resistor

private val e12 = listOf(10, 12, 15, 18, 22, 27, 33, 39, 47, 56, 68, 82)

private fun e12AtOrAbove(value: Double): Double {
    var best = Double.MAX_VALUE
    for (decade in -1..6) {
        for (base in e12) {
            val c = base * 10.0.pow(decade)
            if (c >= value * 0.9999 && c < best) best = c
        }
    }
    return best
}

@Composable
internal fun ColumnScope.LedResistorExperiment() {
    var supply by remember { mutableStateOf(5f) }
    var forward by remember { mutableStateOf(2f) }
    var targetMa by remember { mutableStateOf(10f) }

    val headroom = supply - forward
    val possible = headroom > 0.05f
    val idealR = if (possible) headroom.toDouble() / (targetMa / 1000.0) else 0.0
    val stdR = if (possible) e12AtOrAbove(idealR) else 0.0
    val actualMa = if (possible) (headroom / stdR * 1000.0).toFloat() else 0f
    val powerW = if (possible) (actualMa / 1000f) * (actualMa / 1000f) * stdR.toFloat() else 0f
    val rating = when {
        powerW <= 0.0625f -> "0.125 W or higher"
        powerW <= 0.125f -> "0.25 W or higher"
        powerW <= 0.25f -> "0.5 W or higher"
        powerW <= 0.5f -> "1 W or higher"
        else -> "A higher-rated part"
    }

    LedDiodeLoop(
        supplyText = "${f1(supply)} V",
        resistorText = if (possible) formatOhms(stdR) else "?",
        state = if (possible) DiodeState.FORWARD else DiodeState.OPEN,
        isLed = true,
        brightness = (actualMa / 20f).coerceIn(0f, 1f),
        currentMa = actualMa
    )
    ExpSlider("Supply voltage", "${f1(supply)} V", supply, 3f..12f, 0.5f) { supply = it }
    ExpSlider("LED forward voltage", "${f1(forward)} V", forward, 1.2f..3.6f, 0.1f) { forward = it }
    ExpSlider("Target current", "${targetMa.roundToInt()} mA", targetMa, 2f..20f, 1f) { targetMa = it }

    if (possible) {
        TileRow("Ideal resistance" to formatOhms(idealR), "Standard value (E12)" to formatOhms(stdR))
        TileRow("Actual current" to "${f1(actualMa)} mA", "Resistor power" to "${f3(powerW)} W")
        HintText("R = (Vs − Vf) ÷ I = (${f1(supply)} − ${f1(forward)}) ÷ ${f3(targetMa / 1000f)} = ${formatOhms(idealR)}. The next standard value up is ${formatOhms(stdR)}, which keeps the current at or below the target.")
        HintText("Suggested resistor rating: $rating. Confirm current and dissipation against the LED and resistor datasheets.")
    } else {
        HintText("The supply must be higher than the assumed LED forward voltage. With no voltage across the resistor, no useful current flows.")
    }
    TextButton(onClick = { supply = 5f; forward = 2f; targetMa = 10f }) { Text("Reset experiment") }
}

// ---------------------------------------------------------------- Module 05: diode

@Composable
internal fun ColumnScope.DiodeExperiment() {
    var state by remember { mutableStateOf(DiodeState.FORWARD) }
    var supply by remember { mutableStateOf(5f) }
    var resistance by remember { mutableStateOf(1000f) }

    val currentMa = if (state == DiodeState.FORWARD) (max(supply - 0.7f, 0f) / resistance) * 1000f else 0f

    DiodeStateChips(state) { state = it }
    LedDiodeLoop(
        supplyText = "${f1(supply)} V",
        resistorText = formatOhms(resistance.toDouble()),
        state = state,
        isLed = false,
        brightness = 0f,
        currentMa = currentMa
    )
    ExpSlider("Supply voltage", "${f1(supply)} V", supply, 0f..12f, 0.5f) { supply = it }
    ExpSlider("Series resistance", formatOhms(resistance.toDouble()), resistance, 100f..5000f, 50f) { resistance = it }

    TileRow(
        "Estimated current" to "${f2(currentMa)} mA",
        "Model state" to if (currentMa > 0f) "Conducting" else "Blocking"
    )
    HintText(
        when {
            state == DiodeState.OPEN -> "Open circuit: there is no complete path, so no current flows regardless of polarity."
            state == DiodeState.REVERSE -> "Reverse bias: the diode blocks normal current. Keep the reverse voltage below the diode's rated maximum."
            supply <= 0.7f -> "Below about 0.7 V the diode has not turned on in this model, so almost no current flows."
            else -> "Forward bias: the diode drops about 0.7 V, so the resistor sees ${f1(supply - 0.7f)} V. I = (${f1(supply)} − 0.7) ÷ ${formatOhms(resistance.toDouble())}."
        }
    )

    Text("Diode curve and load line", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    DiodeCurve(state, supply, resistance)
    HintText("Where the load line crosses the diode curve is the operating point. The model assumes a constant 0.7 V forward drop and zero reverse current; real diodes vary with current and temperature.")
    TextButton(onClick = { state = DiodeState.FORWARD; supply = 5f; resistance = 1000f }) { Text("Reset experiment") }
}

@Composable
private fun DiodeCurve(state: DiodeState, supply: Float, resistance: Float) {
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 250f)) {
        val s = size.width / 620f
        val left = 50f
        val right = 590f
        val top = 18f
        val bottom = 205f
        val vMin = -12f
        val vMax = 12f
        val iMaxData = max(10f, supply / resistance * 1000f)
        val iMax = iMaxData * 1.1f

        fun px(v: Float) = (left + (v - vMin) / (vMax - vMin) * (right - left)) * s
        fun py(i: Float) = (bottom - (i / iMax) * (bottom - top)) * s

        // axes
        drawLine(WireGrey, Offset(left * s, bottom * s), Offset(right * s, bottom * s), strokeWidth = 2f * s)
        drawLine(WireGrey, Offset(px(0f), top * s), Offset(px(0f), bottom * s), strokeWidth = 2f * s)
        label("Voltage across diode (V)", ((left + right) / 2f) * s, 238f * s, 11f * s)
        label("-12", px(-12f), 222f * s, 10f * s)
        label("0", px(0f), 222f * s, 10f * s)
        label("12", px(12f), 222f * s, 10f * s)
        label("mA", (left - 20f) * s, (top + 10f) * s, 10f * s)

        // ideal diode curve: no current until 0.7 V, then a vertical rise
        val curve = Path().apply {
            moveTo(px(vMin), py(0f)); lineTo(px(0.7f), py(0f)); lineTo(px(0.7f), py(iMax))
        }
        drawPath(curve, ToolTeal, style = Stroke(4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        label("diode curve", px(6.5f), (top + 12f) * s, 10f * s, ToolTeal)

        // load line (forward connection only)
        if (state == DiodeState.FORWARD && supply > 0f) {
            drawLine(
                LiveOrange, Offset(px(supply), py(0f)), Offset(px(0f), py(supply / resistance * 1000f)),
                strokeWidth = 3f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * s, 8f * s))
            )
            label("load line", px(supply * 0.5f) + 26f * s, py(supply / resistance * 500f) - 8f * s, 10f * s, LiveOrange)
        }

        // operating point
        when (state) {
            DiodeState.FORWARD -> {
                val v = if (supply > 0.7f) 0.7f else supply
                val i = if (supply > 0.7f) (supply - 0.7f) / resistance * 1000f else 0f
                drawCircle(Color.White, 9f * s, Offset(px(v), py(i)))
                drawCircle(BlockRed, 7f * s, Offset(px(v), py(i)))
            }
            DiodeState.REVERSE -> {
                drawCircle(Color.White, 9f * s, Offset(px(-supply), py(0f)))
                drawCircle(BlockRed, 7f * s, Offset(px(-supply), py(0f)))
                label("blocked", px(-supply), (bottom - 12f) * s, 10f * s, BlockRed)
            }
            DiodeState.OPEN -> label("no complete circuit", px(-6f), (top + 40f) * s, 11f * s, BlockRed)
        }
    }
}
