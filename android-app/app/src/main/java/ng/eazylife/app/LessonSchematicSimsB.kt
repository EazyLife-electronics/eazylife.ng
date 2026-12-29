package ng.eazylife.app

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/* Lessons 11–17: power supplies, batteries, soldering, instruments, sensors, buses, microcontroller timers. */

// =============================================================== Module 11: power supply

private class PsuResult(val vin: FloatArray, val vc: FloatArray, val ripple: Double, val vmin: Double, val vavg: Double)

private fun simulatePsu(vrms: Double, c: Double, iLoad: Double, full: Boolean): PsuResult {
    val n = 720
    val dt = 0.02 / 240.0
    val vp = vrms * sqrt(2.0)
    var vc = 0.0
    val vin = FloatArray(n)
    val out = FloatArray(n)
    var lo = 1e9
    var hi = -1e9
    var sum = 0.0
    for (step in -480 until n) {
        val v = vp * sin(2.0 * PI * 50.0 * step * dt)
        val rect = if (full) abs(v) - 1.4 else max(v - 0.7, 0.0)
        vc = if (rect > vc) rect else max(0.0, vc - iLoad * dt / c)
        if (step >= 0) {
            vin[step] = v.toFloat(); out[step] = vc.toFloat()
            lo = min(lo, vc); hi = max(hi, vc); sum += vc
        }
    }
    return PsuResult(vin, out, hi - lo, lo, sum / n)
}

@Composable
internal fun PowerSupplySim() {
    var type by remember { mutableStateOf(1) }
    var vrms by remember { mutableStateOf(9f) }
    var cExp by remember { mutableStateOf(-3f) }
    var ma by remember { mutableStateOf(200f) }
    val full = type == 1
    val c = logVal(cExp)
    val iLoad = ma / 1000.0
    val res = remember(type, vrms, cExp, ma) { simulatePsu(vrms.toDouble(), c, iLoad, full) }
    val vpeak = vrms * sqrt(2.0) - (if (full) 1.4 else 0.7)
    val dropout = res.vmin < 7.0
    val outMin = (res.vmin - 2.0).coerceIn(0.0, 5.0)
    val pReg = if (res.vavg > 7.0) (res.vavg - 5.0) * iLoad else 0.0

    SchChips(listOf("Half-wave (1 diode)", "Full-wave bridge"), type) { type = it }

    SchCanvas(620f / 235f) { s, clock ->
        val live = Live
        // transformer secondary (AC source) on the left
        symSource(s, 40f, 125f, "", ac = true)
        lbl("${sig(vrms.toDouble())} V AC", 40f * s, 160f * s, 10f * s)
        if (full) {
            wire(s, PartInk, 40f, 107f, 40f, 75f, 160f, 75f)
            wire(s, PartInk, 40f, 143f, 40f, 175f, 160f, 175f)
            // four diodes forming the bridge diamond (AC at top and bottom, DC+ right, DC- left)
            rotate(45f, Offset(185f * s, 100f * s)) { symDiode(s, 185f, 100f, 35f) }
            rotate(-45f, Offset(185f * s, 150f * s)) { symDiode(s, 185f, 150f, 35f) }
            rotate(-45f, Offset(135f * s, 100f * s)) { symDiode(s, 135f, 100f, 35f) }
            rotate(45f, Offset(135f * s, 150f * s)) { symDiode(s, 135f, 150f, 35f) }
            wire(s, PartInk, 110f, 125f, 95f, 125f); symGround(s, 95f, 125f)
            wire(s, live, 210f, 125f, 300f, 125f)
            lbl("bridge rectifier", 160f * s, 205f * s, 10f * s)
        } else {
            wire(s, PartInk, 40f, 107f, 40f, 75f, 100f, 75f)
            symDiode(s, 140f, 75f, 40f)
            wire(s, live, 180f, 75f, 210f, 75f, 210f, 125f, 300f, 125f)
            wire(s, PartInk, 40f, 143f, 40f, 200f); symGround(s, 40f, 200f)
            lbl("one diode", 140f * s, 55f * s, 10f * s)
        }
        // filter capacitor, regulator and load
        wire(s, live, 260f, 125f, 260f, 125f)
        rotate(90f, Offset(260f * s, 165f * s)) { symCapacitor(s, 260f, 165f, polar = true) }
        symGround(s, 260f, 205f)
        lbl("C ${fmtF(c)}", 260f * s, 223f * s, 10f * s)
        symBlock(s, 330f, 98f, 90f, 54f, "7805")
        lbl("IN", 338f * s, 94f * s, 9f * s); lbl("OUT", 412f * s, 94f * s, 9f * s)
        wire(s, live, 300f, 125f, 330f, 125f)
        wire(s, if (dropout) Red else live, 420f, 125f, 520f, 125f)
        wire(s, PartInk, 375f, 152f, 375f, 205f); symGround(s, 375f, 205f)
        rotate(90f, Offset(520f * s, 165f * s)) { symResistor(s, 520f, 165f, 36f) }
        lbl("load", 560f * s, 168f * s, 10f * s)
        symGround(s, 520f, 201f)
        lbl(if (dropout) "output sags" else "5 V regulated", 470f * s, 112f * s, 10f * s, if (dropout) Red else ToolTeal)
        flow(s, (clock * (0.3f + ma / 1400f)) % 1f, live, 210f, 125f, 300f, 125f, 330f, 125f)
    }

    // waveform: AC input, filtered DC and regulated output over three mains cycles
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 220f)) {
        val s = size.width / 620f
        plotBox(s, 56f, 14f, 540f, 170f)
        val yMax = max(8.0, vrms * sqrt(2.0) * 1.1)
        fun yOf(v: Double) = (14.0 + 170.0 * (1.0 - v / yMax)).toFloat()
        fun path(color: Color, w: Float, value: (Int) -> Double) {
            val p = Path()
            for (i in res.vc.indices) {
                val x = (56f + 540f * i / (res.vc.size - 1)) * s
                val y = yOf(value(i).coerceIn(-yMax * 0.5, yMax)) * s
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            drawPath(p, color, style = Stroke(w * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        dashed(s, Red, 56f, yOf(7.0), 596f, yOf(7.0))
        lbl("7805 needs ≥ 7 V in", 520f * s, (yOf(7.0) - 5f) * s, 10f * s, Red)
        path(Grey, 2f) { i -> res.vin[i].toDouble() }
        path(PartInk, 3.5f) { i -> res.vc[i].toDouble() }
        path(ToolTeal, 4f) { i -> (res.vc[i] - 2.0).coerceIn(0.0, 5.0) }
        lbl("AC in", 90f * s, 202f * s, 10f * s, ToolMuted); lbl("after diodes + capacitor", 200f * s, 202f * s, 10f * s, PartInk)
        lbl("regulated output", 330f * s, 202f * s, 10f * s, ToolTeal); lbl("60 ms = 3 mains cycles (50 Hz)", 500f * s, 202f * s, 10f * s)
        lbl("0 V", 36f * s, 186f * s, 10f * s); lbl("${sig(yMax, 2)} V", 34f * s, 24f * s, 10f * s)
    }

    SchTiles("Peak after diodes" to volts(vpeak), "Ripple (peak to peak)" to volts(res.ripple), "Lowest input to 7805" to volts(res.vmin))
    SchTiles("Output (worst case)" to volts(if (dropout) outMin else 5.0), "Regulator heat" to sig(pReg, 2) + " W")
    SchSlider("Transformer secondary", "${sig(vrms.toDouble())} V rms", vrms, 6f..18f, 1f) { vrms = it }
    SchSlider("Filter capacitor", fmtF(c), cExp, -4f..-2f, 0.05f) { cExp = it }
    SchSlider("Load current", "${ma.roundToInt()} mA", ma, 10f..1000f, 10f) { ma = it }
    HintText(
        (if (dropout) "The filtered voltage dips below about 7 V between peaks, so the 7805 drops out and the 5 V rail sags. Use a larger capacitor, a lower load or a higher secondary voltage. " else "Input never falls below the regulator's dropout, so the output stays at 5 V. ") +
            "Ripple ≈ I ÷ (f × C) with f = ${if (full) "100" else "50"} Hz. " +
            if (pReg > 1.0) "A linear regulator burns (Vin − 5 V) × I as heat: about ${sig(pReg, 2)} W here, roughly ${sig(pReg * 65, 2)} °C above ambient without a heatsink." else "Regulator heat is modest here."
    )
    HintText("Diode drop 0.7 V each (two in the bridge path). Mains frequency 50 Hz. Ideal transformer: real ones sag under load.")
}

// =============================================================== Module 12: battery pack, fuse and BMS

private fun cellVoltage(soc: Double): Double = when {
    soc > 0.8 -> 3.9 + (soc - 0.8) / 0.2 * 0.3
    soc > 0.2 -> 3.55 + (soc - 0.2) / 0.6 * 0.35
    else -> 3.0 + soc / 0.2 * 0.55
}

private fun DrawScope.symFuse(s: Float, cx: Float, cy: Float, blown: Boolean) {
    l(s, PartInk, cx - 40f, cy, cx - 22f, cy); l(s, PartInk, cx + 22f, cy, cx + 40f, cy)
    drawRoundRect(Color.White, Offset((cx - 22f) * s, (cy - 8f) * s), Size(44f * s, 16f * s), CornerRadius(3f * s))
    drawRoundRect(if (blown) Red else PartInk, Offset((cx - 22f) * s, (cy - 8f) * s), Size(44f * s, 16f * s), CornerRadius(3f * s), style = Stroke(2.5f * s))
    if (!blown) l(s, PartInk, cx - 22f, cy, cx + 22f, cy, 2f) else { l(s, Red, cx - 6f, cy - 5f, cx + 6f, cy + 5f, 2.5f); l(s, Red, cx + 6f, cy - 5f, cx - 6f, cy + 5f, 2.5f) }
}

@Composable
internal fun BatteryPackSim() {
    var series by remember { mutableStateOf(3f) }
    var parallel by remember { mutableStateOf(2f) }
    var amps by remember { mutableStateOf(3f) }
    var fuseIdx by remember { mutableStateOf(2) }
    var soc by remember { mutableStateOf(80f) }
    val fuses = listOf(1.0, 2.0, 5.0, 10.0, 15.0)
    val sN = series.roundToInt()
    val pN = parallel.roundToInt()
    val fuseA = fuses[fuseIdx]
    val cellAh = 2.5
    val cellMaxA = 2.0 * cellAh
    val s01 = soc / 100.0
    val vCell = cellVoltage(s01)
    val vPack = sN * vCell
    val capAh = pN * cellAh
    val energyWh = sN * 3.7 * capAh * s01
    val perCell = amps / pN
    val runtimeH = if (amps > 0) capAh * s01 / amps else 0.0
    val fuseBlown = amps > fuseA * 1.5
    val bmsOver = perCell > cellMaxA
    val bmsUnder = vCell <= 3.0 || s01 <= 0.02
    val cutOff = fuseBlown || bmsOver || bmsUnder
    val status = when { fuseBlown -> "FUSE OPENS"; bmsOver -> "BMS: OVER-CURRENT CUT-OFF"; bmsUnder -> "BMS: UNDER-VOLTAGE CUT-OFF"; else -> "Delivering power" }

    SchCanvas(620f / 235f) { s, clock ->
        val rightX = 60f + 54f * sN
        val live = if (!cutOff) Live else Grey
        val lastY = 90f + 42f * (pN - 1)
        for (row in 0 until pN) {
            val y = 90f + 42f * row
            wire(s, live, 60f, y, rightX, y)
            for (i in 0 until sN) {
                val cx = 60f + 27f + 54f * i
                drawRoundRect(Color.White, Offset((cx - 20f) * s, (y - 14f) * s), Size(40f * s, 28f * s), CornerRadius(4f * s))
                rotate(90f, Offset(cx * s, y * s)) { symBattery(s, cx, y) }
            }
        }
        wire(s, live, 60f, 90f, 60f, 215f, 540f, 215f, 540f, 140f)
        wire(s, live, rightX, 30f, rightX, lastY)
        wire(s, live, rightX, 30f, 290f, 30f)
        symFuse(s, 330f, 30f, fuseBlown); lbl("fuse ${sig(fuseA)} A", 330f * s, 12f * s, 10f * s, if (fuseBlown) Red else ToolMuted)
        wire(s, live, 370f, 30f, 395f, 30f)
        symBlock(s, 395f, 12f, 80f, 36f, "BMS")
        wire(s, live, 475f, 30f, 540f, 30f, 540f, 70f)
        rotate(90f, Offset(540f * s, 105f * s)) { symResistor(s, 540f, 105f, 36f) }
        lbl("load", 578f * s, 108f * s, 10f * s)
        lbl("${sN}S${pN}P  ·  ${f1(vPack)} V  ·  ${f1(capAh)} Ah", 200f * s, 232f * s, 11f * s, ToolInk)
        if (!cutOff) flow(s, (clock * (0.25f + amps / 20f)) % 1f, Live, rightX, lastY, rightX, 30f, 290f, 30f, 540f, 30f, 540f, 70f)
        if (cutOff) lbl(status, 330f * s, 80f * s, 11f * s, Red)
    }

    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 190f)) {
        val s = size.width / 620f
        plotBox(s, 56f, 14f, 540f, 140f)
        plotCurve(s, 56f, 14f, 540f, 140f, ToolTeal, 4f) { u ->
            val used = 1.0 - u
            ((cellVoltage(used) - 2.8) / (4.2 - 2.8)).toFloat()
        }
        val cutY = 14f + 140f * (1f - ((3.0 - 2.8) / 1.4).toFloat())
        dashed(s, Red, 56f, cutY, 596f, cutY); lbl("3.0 V BMS cut-off", 150f * s, (cutY - 5f) * s, 10f * s, Red)
        val px = 56f + 540f * (1f - soc / 100f)
        val py = 14f + 140f * (1f - ((vCell - 2.8) / 1.4).toFloat())
        dashed(s, Live, px, 14f, px, 154f)
        drawCircle(Color.White, 8f * s, Offset(px * s, py * s)); drawCircle(Red, 6f * s, Offset(px * s, py * s))
        lbl("full", 56f * s, 172f * s, 10f * s); lbl("empty", 590f * s, 172f * s, 10f * s); lbl("capacity used", 330f * s, 186f * s, 10f * s, ToolInk)
        lbl("4.2 V", 34f * s, 24f * s, 10f * s); lbl("2.8 V", 34f * s, 156f * s, 10f * s)
    }

    SchTiles("Pack voltage" to volts(vPack), "Cell voltage" to volts(vCell), "Energy left" to sig(energyWh, 3) + " Wh")
    SchTiles("Current per cell" to "${f1(perCell.toFloat())} A", "Runtime at this load" to (if (runtimeH >= 1) sig(runtimeH, 2) + " h" else sig(runtimeH * 60, 2) + " min"))
    Text(status, color = if (cutOff) Red else Brand.teal, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 13.sp)
    SchChips(fuses.map { "${sig(it)} A" }, fuseIdx) { fuseIdx = it }
    SchSlider("Cells in series (S)", "$sN", series, 1f..4f, 1f) { series = it }
    SchSlider("Cells in parallel (P)", "$pN", parallel, 1f..3f, 1f) { parallel = it }
    SchSlider("Load current", "${f1(amps)} A", amps, 0.5f..15f, 0.5f) { amps = it }
    SchSlider("State of charge", "${soc.roundToInt()}%", soc, 0f..100f, 1f) { soc = it }
    HintText("Series cells add voltage; parallel cells add capacity and share the current. Fuse ${sig(fuseA)} A opens above about ${sig(fuseA * 1.5)} A. Each 2.5 Ah cell is limited to about 2C (5 A) here, so a ${pN}P pack allows about ${sig(pN * cellMaxA)} A before the BMS cuts off.")
    HintText("Li-ion model: 4.2 V full, 3.7 V nominal, 3.0 V cut-off per cell. Real packs need cell balancing, temperature sensing and a fuse sized for the wiring, not just the load.")
}

private fun f1(x: Float) = String.format(java.util.Locale.US, "%.1f", x)
private fun f1(x: Double) = String.format(java.util.Locale.US, "%.1f", x)

// =============================================================== Module 13: soldering joint quality

@Composable
internal fun SolderJointSim() {
    var temp by remember { mutableStateOf(340f) }
    var time by remember { mutableStateOf(3f) }
    var amount by remember { mutableStateOf(55f) }

    val heat = ((temp - 250f) / 70f).coerceIn(0f, 1f) * (time / 2.5f).coerceIn(0f, 1f)
    val overheated = temp > 400f && time > 4f || temp > 430f
    val verdict = when {
        overheated -> 0
        heat < 0.6f -> 1
        amount < 30f -> 2
        amount > 78f -> 3
        else -> 4
    }
    val names = listOf("Overheated joint", "Cold joint", "Insufficient solder", "Too much solder", "Good joint")
    val advice = listOf(
        "The pad can lift and the flux burns brown. Use less heat or shorter contact, and keep the iron on for about 2–4 seconds.",
        "The solder did not flow and wet both surfaces. It looks dull and balled up, and may work intermittently. Reheat the joint properly and add a little fresh solder.",
        "The hole is not filled and the pad is only partly covered, so the joint is mechanically weak and may crack.",
        "A blob can hide a poor joint and bridge to neighbouring pads. Remove the excess with a wick or pump and re-make the joint.",
        "A smooth, shiny, concave fillet that wets the lead and pad: a reliable electrical and mechanical joint."
    )
    val resistance = when (verdict) { 4 -> "≈ 0.005 Ω"; 2 -> "≈ 0.05 Ω"; 3 -> "≈ 0.008 Ω"; 1 -> "OPEN / intermittent"; else -> "unreliable" }
    val beeps = verdict == 4 || verdict == 3 || verdict == 2

    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 250f)) {
        val s = size.width / 620f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        // board with a plated hole, lead through it, solder on the underside
        drawRect(Color(0xFF2F7D4F), o(60f, 95f), Size(500f * s, 36f * s))
        drawRect(Color(0xFFD99A4E), o(60f, 131f), Size(500f * s, 6f * s))
        val padL = 230f; val padR = 390f
        drawRect(Color(0xFF2F7D4F), o(padL - 6f, 95f), Size(0f, 36f * s))
        drawRect(Color(0xFFF5F7F6), o(300f, 95f), Size(20f * s, 42f * s))   // hole
        // component body above the board and the lead through the hole
        drawRoundRect(Color(0xFF334155), o(250f, 40f), Size(120f * s, 52f * s), CornerRadius(6f * s))
        drawRect(Color(0xFFB0B7B5), o(305f, 92f), Size(10f * s, 90f * s))
        // underside copper pad
        drawRect(Color(0xFFD99A4E), o(padL, 137f), Size((padR - padL) * s, 6f * s))
        // solder shape
        val solderColor = if (verdict == 1) Color(0xFF8B8F8D) else Color(0xFFE5E9E8)
        val volume = amount / 100f
        val path = Path()
        when (verdict) {
            4 -> { // concave fillet from lead to pad edges
                path.moveTo(o(padL, 143f).x, o(padL, 143f).y)
                path.quadraticBezierTo(o(290f, 143f).x, o(290f, 143f).y, o(305f, 118f).x, o(305f, 118f).y)
                path.lineTo(o(315f, 118f).x, o(315f, 118f).y)
                path.quadraticBezierTo(o(330f, 143f).x, o(330f, 143f).y, o(padR, 143f).x, o(padR, 143f).y)
                path.close()
            }
            2 -> { // thin film, partly covering the pad
                path.moveTo(o(262f, 143f).x, o(262f, 143f).y)
                path.quadraticBezierTo(o(295f, 136f).x, o(295f, 136f).y, o(305f, 130f).x, o(305f, 130f).y)
                path.lineTo(o(315f, 130f).x, o(315f, 130f).y)
                path.quadraticBezierTo(o(325f, 136f).x, o(325f, 136f).y, o(358f, 143f).x, o(358f, 143f).y)
                path.close()
            }
            3 -> { // convex blob
                path.moveTo(o(padL - 10f, 143f).x, o(padL - 10f, 143f).y)
                path.quadraticBezierTo(o(260f, 205f).x, o(260f, 205f).y, o(310f, 208f).x, o(310f, 208f).y)
                path.quadraticBezierTo(o(360f, 205f).x, o(360f, 205f).y, o(padR + 10f, 143f).x, o(padR + 10f, 143f).y)
                path.close()
            }
            1 -> { // ball that has not wetted the pad
                path.addOval(androidx.compose.ui.geometry.Rect(o(272f, 150f), Size((72f + 30f * volume) * s, (50f + 20f * volume) * s)))
            }
            else -> { // overheated: lifted pad, scorched ring
                path.moveTo(o(padL, 150f).x, o(padL, 150f).y)
                path.quadraticBezierTo(o(290f, 165f).x, o(290f, 165f).y, o(305f, 130f).x, o(305f, 130f).y)
                path.lineTo(o(315f, 130f).x, o(315f, 130f).y)
                path.quadraticBezierTo(o(335f, 165f).x, o(335f, 165f).y, o(padR, 150f).x, o(padR, 150f).y)
                path.close()
                drawRect(Color(0xFFD99A4E), o(padL, 143f), Size(0f, 0f))
            }
        }
        if (verdict == 0) {
            drawRect(Color(0xFF5B3A1E).copy(alpha = 0.75f), o(padL - 20f, 131f), Size((padR - padL + 40f) * s, 7f * s))
            l(s, Color(0xFFD99A4E), padL, 148f, padR, 138f, 5f)
        }
        drawPath(path, solderColor)
        drawPath(path, Color(0xFF6B7280), style = Stroke(2f * s))
        if (verdict == 1) {
            for (i in 0 until 14) drawCircle(Color(0xFF6B7280), 2f * s, o(285f + (i * 37) % 62, 160f + (i * 53) % 28))
        } else if (verdict == 4 || verdict == 3) {
            drawCircle(Color.White.copy(alpha = 0.7f), 4f * s, o(290f, 138f))
        }
        lbl("component body", 310f * s, 34f * s, 11f * s, ToolMuted)
        lbl("lead", 345f * s, 116f * s, 10f * s, ToolMuted, Paint.Align.LEFT)
        lbl("PCB", 90f * s, 114f * s, 11f * s, Color.White)
        lbl("copper pad", 200f * s, 160f * s, 10f * s, ToolMuted, Paint.Align.RIGHT)
        lbl(names[verdict], 470f * s, 190f * s, 14f * s, if (verdict == 4) ToolTeal else Red)
        lbl("side view of a through-hole joint", 310f * s, 240f * s, 10f * s, ToolMuted)
    }

    SchTiles("Joint verdict" to names[verdict], "Joint resistance" to resistance, "Continuity beep" to if (beeps) "BEEP" else "no beep")
    SchSlider("Iron temperature", "${temp.roundToInt()} °C", temp, 250f..450f, 5f) { temp = it }
    SchSlider("Heating time on joint", "${f1(time)} s", time, 0.5f..6f, 0.5f) { time = it }
    SchSlider("Solder amount", "${amount.roundToInt()}%", amount, 0f..100f, 5f) { amount = it }
    HintText(advice[verdict])
    HintText("Teaching model: lead-free solder usually wants roughly 320–380 °C at the tip. Heat the pad and lead together, then feed solder to the joint rather than to the iron. Always check a doubtful joint with a continuity test and, when you can, a magnifier.")
}

// =============================================================== Module 14: oscilloscope and multimeter

@Composable
internal fun ScopeSim() {
    var wave by remember { mutableStateOf(0) }
    var amp by remember { mutableStateOf(2f) }
    var offset by remember { mutableStateOf(0f) }
    var fExp by remember { mutableStateOf(3f) }
    var vdIdx by remember { mutableStateOf(3) }
    var tdIdx by remember { mutableStateOf(3) }
    val vdivs = listOf(0.1, 0.2, 0.5, 1.0, 2.0, 5.0)
    val tdivs = listOf(10e-6, 50e-6, 200e-6, 1e-3, 5e-3, 20e-3, 100e-3)
    val freq = logVal(fExp)
    val vdiv = vdivs[vdIdx]
    val tdiv = tdivs[tdIdx]
    val cycles = freq * tdiv * 10.0
    val rms = when (wave) { 0 -> amp / sqrt(2.0); 1 -> amp.toDouble(); else -> amp / sqrt(3.0) }
    val clipped = (abs(offset) + amp) > vdiv * 4.0

    SchChips(listOf("Sine", "Square", "Triangle"), wave) { wave = it }

    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 330f)) {
        val s = size.width / 620f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        drawRoundRect(Color(0xFF0B1F1A), o(0f, 0f), Size(620f * s, 330f * s), CornerRadius(12f * s))
        val gx = 30f; val gy = 20f; val gw = 560f; val gh = 280f   // 10 x 8 divisions
        for (i in 0..10) l(s, Color(0xFF1F4A3F), gx + gw * i / 10f, gy, gx + gw * i / 10f, gy + gh, if (i == 5) 1.8f else 0.9f)
        for (j in 0..8) l(s, Color(0xFF1F4A3F), gx, gy + gh * j / 8f, gx + gw, gy + gh * j / 8f, if (j == 4) 1.8f else 0.9f)
        val trace = Path()
        var started = false
        val n = 560
        for (i in 0..n) {
            val t = (i.toDouble() / n) * 10.0 * tdiv
            val ph = (t * freq) % 1.0
            val unit = when (wave) {
                0 -> sin(2.0 * PI * ph)
                1 -> if (ph < 0.5) 1.0 else -1.0
                else -> if (ph < 0.25) ph * 4 else if (ph < 0.75) 2.0 - ph * 4 else ph * 4 - 4.0
            }
            val v = offset + amp * unit
            val yDiv = v / vdiv
            val y = (gy + gh / 2f - (yDiv * gh / 8f)).toFloat().coerceIn(gy - 4f, gy + gh + 4f)
            val x = gx + gw * i / n
            if (!started) { trace.moveTo(x * s, y * s); started = true } else trace.lineTo(x * s, y * s)
        }
        drawPath(trace, Color(0xFF52FFC5), style = Stroke(3f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        lbl("${sig(vdiv)} V/div", 80f * s, 318f * s, 11f * s, Color(0xFF52FFC5)); lbl(fmtT(tdiv) + "/div", 310f * s, 318f * s, 11f * s, Color(0xFF52FFC5))
        lbl("ground", (gx + 24f) * s, (gy + gh / 2f - 4f) * s, 9f * s, Color(0xFF52FFC5).copy(alpha = 0.6f))
    }

    SchTiles("Peak to peak" to volts(2.0 * amp), "Frequency" to fmtHz(freq), "Period" to fmtT(1.0 / freq))
    SchTiles("DMM DC volts" to volts(offset.toDouble()), "DMM AC volts (rms)" to volts(rms), "Cycles on screen" to sig(cycles, 2))
    SchChips(vdivs.map { sig(it) }, vdIdx) { vdIdx = it }
    Text("Volts per division", color = Brand.muted, fontSize = 11.sp)
    SchChips(tdivs.map { fmtT(it) }, tdIdx) { tdIdx = it }
    Text("Time per division", color = Brand.muted, fontSize = 11.sp)
    SchSlider("Signal amplitude (peak)", volts(amp.toDouble()), amp, 0.1f..8f, 0.1f) { amp = it }
    SchSlider("DC offset", volts(offset.toDouble()), offset, -4f..4f, 0.1f) { offset = it }
    SchSlider("Signal frequency", fmtHz(freq), fExp, 1f..5f, 0.05f) { fExp = it }
    HintText(
        when {
            clipped -> "The trace runs off the screen. Increase volts per division, or reduce the amplitude or offset."
            cycles < 1.0 -> "Less than one cycle is on screen. Increase time per division to see the whole waveform."
            cycles > 12.0 -> "Too many cycles are packed together. Reduce time per division to see the detail."
            else -> "A good view: a few clear cycles, filling most of the screen height. Measure the period by counting divisions, then frequency = 1 ÷ period."
        }
    )
    HintText("A multimeter reports the average (DC) and the true-RMS of the AC part; a scope shows the actual shape. Square wave rms = peak, sine = peak ÷ √2, triangle = peak ÷ √3. A basic meter that is not true-RMS can read a non-sine wave wrongly.")
}

// =============================================================== Module 15: analog sensor and ADC

private fun noise(i: Int): Double {
    val x = sin(i * 12.9898) * 43758.5453
    return (x - floor(x)) * 2.0 - 1.0
}

@Composable
internal fun SensorAdcSim() {
    var sensor by remember { mutableStateOf(0) }
    var tempC by remember { mutableStateOf(25f) }
    var luxExp by remember { mutableStateOf(2f) }
    var rExp by remember { mutableStateOf(4f) }
    var noiseLsb by remember { mutableStateOf(5f) }
    var avgIdx by remember { mutableStateOf(2) }
    val avgN = listOf(1, 4, 16, 64)[avgIdx]
    val thermistor = sensor == 0
    val rFixed = logVal(rExp)
    val lux = logVal(luxExp)
    val vcc = 5.0

    fun thermR(t: Double) = 10_000.0 * exp(3950.0 * (1.0 / (t + 273.15) - 1.0 / 298.15))
    fun ldrR(l: Double) = 20_000.0 * (l / 10.0).pow(-0.7)
    val rSensor = if (thermistor) thermR(tempC.toDouble()) else ldrR(lux)
    val vout = if (thermistor) vcc * rSensor / (rSensor + rFixed) else vcc * rFixed / (rSensor + rFixed)
    val adc = (vout / vcc * 1023.0).roundToInt().coerceIn(0, 1023)
    val readback = if (thermistor) {
        val rt = rFixed * adc / max(1.0, 1023.0 - adc)
        1.0 / (1.0 / 298.15 + ln(max(rt, 1e-3) / 10_000.0) / 3950.0) - 273.15
    } else {
        val rl = rFixed * (1023.0 - adc) / max(1.0, adc.toDouble())
        10.0 * (rl / 20_000.0).pow(-1.0 / 0.7)
    }

    SchChips(listOf("Thermistor (to GND)", "LDR (to Vcc)"), sensor) { sensor = it }

    SchCanvas(620f / 230f) { s, clock ->
        wire(s, PartInk, 150f, 25f, 150f, 30f)
        wire(s, PartInk, 80f, 25f, 150f, 25f)
        lbl("5 V", 70f * s, 29f * s, 11f * s, ToolInk)
        rotate(90f, Offset(150f * s, 70f * s)) { symResistor(s, 150f, 70f, 40f) }
        wire(s, PartInk, 150f, 110f, 150f, 120f)
        rotate(90f, Offset(150f * s, 160f * s)) { symResistor(s, 150f, 160f, 40f) }
        wire(s, PartInk, 150f, 200f, 150f, 205f); symGround(s, 150f, 205f)
        // mark the sensor with a diagonal line (and light arrows for the LDR)
        val sy = if (thermistor) 160f else 70f
        l(s, Red, 128f, sy + 24f, 172f, sy - 24f, 2.5f)
        if (!thermistor) { l(s, Live, 100f, sy - 30f, 120f, sy - 14f, 2.5f); l(s, Live, 100f, sy - 8f, 120f, sy + 8f, 2.5f) }
        lbl(if (thermistor) "NTC thermistor ${formatOhms(rSensor)}" else "fixed ${formatOhms(rFixed)}", 105f * s, (if (thermistor) 164f else 74f) * s, 10f * s, ToolMuted, Paint.Align.RIGHT)
        lbl(if (thermistor) "fixed ${formatOhms(rFixed)}" else "LDR ${formatOhms(rSensor)}", 105f * s, (if (thermistor) 74f else 164f) * s, 10f * s, ToolMuted, Paint.Align.RIGHT)
        wire(s, if (adc > 0) Live else PartInk, 150f, 115f, 330f, 115f)
        drawCircle(PartInk, 4f * s, Offset(150f * s, 115f * s))
        symBlock(s, 330f, 85f, 130f, 60f, "ADC · A0")
        lbl("Vout ${volts(vout)}", 240f * s, 105f * s, 11f * s, ToolTeal)
        wire(s, PartInk, 460f, 115f, 500f, 115f)
        lbl("${adc}", 555f * s, 112f * s, 24f * s, ToolInk); lbl("of 1023", 555f * s, 134f * s, 10f * s)
        flow(s, (clock * 0.5f) % 1f, Live, 150f, 115f, 330f, 115f)
    }

    // response curve of the divider with the operating point
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 190f)) {
        val s = size.width / 620f
        plotBox(s, 56f, 14f, 540f, 140f)
        val value: (Float) -> Double = { u ->
            if (thermistor) { val t = -10.0 + u * 120.0; val r = thermR(t); vcc * r / (r + rFixed) }
            else { val l = 10.0.pow(u * 4.0); val r = ldrR(l); vcc * rFixed / (r + rFixed) }
        }
        plotCurve(s, 56f, 14f, 540f, 140f, ToolTeal, 4f) { u -> (value(u) / vcc).toFloat() }
        val u0 = if (thermistor) (tempC + 10f) / 120f else luxExp / 4f
        val px = 56f + 540f * u0
        val py = 14f + 140f * (1f - (vout / vcc).toFloat())
        dashed(s, Live, px, 14f, px, 154f)
        drawCircle(Color.White, 8f * s, Offset(px * s, py * s)); drawCircle(Red, 6f * s, Offset(px * s, py * s))
        lbl(if (thermistor) "-10 °C" else "1 lux", 56f * s, 172f * s, 10f * s); lbl(if (thermistor) "110 °C" else "10,000 lux", 580f * s, 172f * s, 10f * s)
        lbl("0 V", 36f * s, 156f * s, 10f * s); lbl("5 V", 36f * s, 24f * s, 10f * s)
        lbl(if (thermistor) "divider output against temperature (not a straight line)" else "divider output against light level (log scale)", 330f * s, 188f * s, 10f * s, ToolInk)
    }

    // noisy ADC samples and the averaged result
    SchCanvas(620f / 170f) { s, clock ->
        plotBox(s, 56f, 10f, 540f, 120f)
        val idx0 = (clock * 18f).toInt()
        val shown = 60
        fun sample(i: Int) = adc + noise(i) * noiseLsb
        val raw = Path(); val avg = Path()
        for (k in 0 until shown) {
            val i = idx0 - shown + k
            val x = (56f + 540f * k / (shown - 1)) * s
            fun yOf(v: Double) = (10f + 120f * (0.5f - ((v - adc) / 80.0).toFloat())) * s
            var sum = 0.0
            for (m in 0 until avgN) sum += sample(i - m)
            if (k == 0) { raw.moveTo(x, yOf(sample(i))); avg.moveTo(x, yOf(sum / avgN)) } else { raw.lineTo(x, yOf(sample(i))); avg.lineTo(x, yOf(sum / avgN)) }
        }
        l(s, Grey, 56f, 70f, 596f, 70f, 1.5f)
        drawPath(raw, Grey, style = Stroke(2.2f * s, join = StrokeJoin.Round))
        drawPath(avg, ToolTeal, style = Stroke(3.6f * s, join = StrokeJoin.Round))
        lbl("raw ADC samples", 130f * s, 150f * s, 10f * s, ToolMuted); lbl("averaged over $avgN", 270f * s, 150f * s, 10f * s, ToolTeal)
        lbl("true value $adc", 480f * s, 150f * s, 10f * s, ToolInk)
        lbl("±40 counts shown", 330f * s, 166f * s, 10f * s)
    }

    SchTiles("Sensor resistance" to formatOhms(rSensor), "ADC code" to "$adc / 1023", if (thermistor) "Temperature back-calculated" to "${f1(readback.toFloat())} °C" else "Light back-calculated" to "${sig(readback, 3)} lux")
    SchTiles("Noise after averaging" to "≈ ${f1((noiseLsb / sqrt(avgN.toDouble())).toFloat())} counts", "Resolution (10-bit)" to "4.9 mV per count")
    if (thermistor) SchSlider("Temperature", "${f1(tempC)} °C", tempC, -10f..110f, 1f) { tempC = it }
    else SchSlider("Light level", "${sig(lux)} lux", luxExp, 0f..4f, 0.05f) { luxExp = it }
    SchSlider("Fixed resistor", formatOhms(rFixed), rExp, 3f..5f, 0.05f) { rExp = it }
    SchSlider("Noise on the ADC", "±${noiseLsb.roundToInt()} counts", noiseLsb, 0f..20f, 1f) { noiseLsb = it }
    SchChips(listOf("No averaging", "Average 4", "Average 16", "Average 64"), avgIdx) { avgIdx = it }
    HintText("The best sensitivity is where the curve is steepest, which happens when the fixed resistor is close to the sensor's resistance at the middle of your range. Averaging N samples cuts random noise by about √N, at the cost of a slower response. Thermistor: NTC 10 kΩ at 25 °C, β = 3950. LDR: about 20 kΩ at 10 lux.")
}

// =============================================================== Module 16: I²C, SPI and UART

private class Lane(val name: String, val levels: BooleanArray)
private class BitLabel(val startSlot: Int, val slots: Int, val text: String)

private fun bitsOf(value: Int, count: Int): List<Boolean> = (count - 1 downTo 0).map { (value shr it) and 1 == 1 }

@Composable
internal fun CommsSim() {
    var proto by remember { mutableStateOf(0) }
    var data by remember { mutableStateOf(0xA5.toFloat()) }
    var speedIdx by remember { mutableStateOf(0) }
    var rpExp by remember { mutableStateOf(3.7f) }
    var cbPf by remember { mutableStateOf(100f) }
    val byte = data.roundToInt()
    val addr = 0x48

    val lanes = ArrayList<Lane>()
    val labels = ArrayList<BitLabel>()
    var slots = 0
    val speeds = when (proto) { 2 -> listOf(9600.0, 57600.0, 115200.0); 0 -> listOf(100e3, 400e3, 1e6); else -> listOf(1e6, 4e6, 8e6) }
    val speed = speeds[speedIdx.coerceIn(0, 2)]

    when (proto) {
        0 -> { // I2C write: START, address+W, ACK, data, ACK, STOP
            val scl = ArrayList<Boolean>(); val sda = ArrayList<Boolean>()
            fun slot(c: Boolean, d: Boolean) { scl.add(c); sda.add(d) }
            slot(true, true); slot(true, false); slot(false, false)
            labels.add(BitLabel(0, 3, "S"))
            fun sendBit(b: Boolean, text: String) {
                labels.add(BitLabel(scl.size, 4, text))
                slot(false, b); slot(true, b); slot(true, b); slot(false, b)
            }
            val aBits = bitsOf(addr, 7)
            aBits.forEachIndexed { i, b -> sendBit(b, "A${6 - i}") }
            sendBit(false, "W"); sendBit(false, "ACK")
            bitsOf(byte, 8).forEachIndexed { i, b -> sendBit(b, "D${7 - i}") }
            sendBit(false, "ACK")
            labels.add(BitLabel(scl.size, 3, "P"))
            slot(false, false); slot(true, false); slot(true, true)
            lanes.add(Lane("SCL", scl.toBooleanArray())); lanes.add(Lane("SDA", sda.toBooleanArray()))
            slots = scl.size
        }
        1 -> { // SPI mode 0: CS low, 8 clocks, MOSI and a MISO reply
            val cs = ArrayList<Boolean>(); val clk = ArrayList<Boolean>(); val mosi = ArrayList<Boolean>(); val miso = ArrayList<Boolean>()
            fun slot(c: Boolean, k: Boolean, o: Boolean, i: Boolean) { cs.add(c); clk.add(k); mosi.add(o); miso.add(i) }
            slot(true, false, false, false); slot(false, false, false, false)
            val mBits = bitsOf(byte, 8); val rBits = bitsOf(byte xor 0xFF, 8)
            for (i in 0 until 8) {
                labels.add(BitLabel(cs.size, 4, "D${7 - i}"))
                slot(false, false, mBits[i], rBits[i]); slot(false, false, mBits[i], rBits[i]); slot(false, true, mBits[i], rBits[i]); slot(false, true, mBits[i], rBits[i])
            }
            slot(false, false, false, false); slot(true, false, false, false)
            lanes.add(Lane("CS", cs.toBooleanArray())); lanes.add(Lane("SCLK", clk.toBooleanArray()))
            lanes.add(Lane("MOSI", mosi.toBooleanArray())); lanes.add(Lane("MISO", miso.toBooleanArray()))
            slots = cs.size
        }
        else -> { // UART 8N1, LSB first
            val tx = ArrayList<Boolean>()
            fun bit(b: Boolean, text: String) { labels.add(BitLabel(tx.size, 4, text)); repeat(4) { tx.add(b) } }
            repeat(4) { tx.add(true) }
            bit(false, "START")
            for (i in 0 until 8) bit((byte shr i) and 1 == 1, "D$i")
            bit(true, "STOP")
            repeat(4) { tx.add(true) }
            lanes.add(Lane("TX", tx.toBooleanArray()))
            slots = tx.size
        }
    }

    val frameBits = when (proto) { 0 -> 20.0; 1 -> 8.0; else -> 10.0 }
    val frameTime = frameBits / speed
    val rp = logVal(rpExp)
    val riseNs = 0.8473 * rp * cbPf * 1e-12 * 1e9
    val riseLimit = if (speed >= 1e6) 120.0 else if (speed >= 400e3) 300.0 else 1000.0
    val riseOk = riseNs <= riseLimit

    SchChips(listOf("I²C", "SPI", "UART"), proto) { proto = it; speedIdx = 0 }

    SchCanvas(620f / 200f) { s, clock ->
        val ph = (clock * 0.7f) % 1f
        when (proto) {
            0 -> {
                symBlock(s, 30f, 55f, 100f, 100f, "MCU")
                wire(s, PartInk, 130f, 85f, 560f, 85f); wire(s, PartInk, 130f, 125f, 560f, 125f)
                lbl("SDA", 150f * s, 80f * s, 10f * s); lbl("SCL", 150f * s, 120f * s, 10f * s)
                wire(s, PartInk, 200f, 25f, 330f, 25f)
                for (x in listOf(230f, 290f)) { wire(s, PartInk, x, 25f, x, 38f); rotate(90f, Offset(x * s, 62f * s)) { symResistor(s, x, 62f, 24f) }; }
                wire(s, PartInk, 230f, 86f, 230f, 85f); wire(s, PartInk, 290f, 86f, 290f, 125f)
                lbl("Vcc", 190f * s, 29f * s, 10f * s); lbl("pull-ups Rp", 260f * s, 17f * s, 10f * s)
                symBlock(s, 400f, 60f, 80f, 90f, "0x48")
                symBlock(s, 510f, 60f, 70f, 90f, "0x68")
                for (x in listOf(430f, 540f)) { wire(s, PartInk, x, 85f, x, 85f) }
                flow(s, ph, Live, 130f, 85f, 560f, 85f)
            }
            1 -> {
                symBlock(s, 30f, 30f, 100f, 140f, "MCU")
                symBlock(s, 440f, 30f, 120f, 140f, "SPI device")
                val ys = listOf(55f to "SCLK →", 85f to "MOSI →", 115f to "← MISO", 145f to "CS →")
                ys.forEach { (y, t) -> wire(s, PartInk, 130f, y, 440f, y); lbl(t, 285f * s, (y - 5f) * s, 10f * s) }
                flow(s, ph, Live, 130f, 85f, 440f, 85f)
            }
            else -> {
                symBlock(s, 30f, 30f, 120f, 140f, "Device A")
                symBlock(s, 470f, 30f, 120f, 140f, "Device B")
                wire(s, PartInk, 150f, 75f, 470f, 75f); lbl("A TX → B RX", 310f * s, 69f * s, 10f * s)
                wire(s, PartInk, 150f, 125f, 470f, 125f); lbl("B TX → A RX", 310f * s, 119f * s, 10f * s)
                wire(s, PartInk, 150f, 160f, 470f, 160f); lbl("common GND", 310f * s, 154f * s, 10f * s)
                flow(s, ph, Live, 150f, 75f, 470f, 75f)
            }
        }
    }

    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 250f)) {
        val s = size.width / 620f
        val laneH = 150f / lanes.size
        val x0 = 60f
        val w = 530f
        val slotW = w / slots
        drawRoundRect(Color(0xFFF1F7F5), Offset(0f, 0f), Size(620f * s, 250f * s), CornerRadius(10f * s))
        labels.forEach { b ->
            val bx = x0 + b.startSlot * slotW
            l(s, Color(0xFFDCE8E4), bx, 30f, bx, 190f, 1f)
            lbl(b.text, (bx + b.slots * slotW / 2f) * s, 22f * s, if (b.text.length > 2) 8f * s else 9.5f * s, if (b.text == "ACK" || b.text == "S" || b.text == "P" || b.text == "START" || b.text == "STOP") Red else ToolInk)
        }
        lanes.forEachIndexed { li, lane ->
            val top = 36f + li * laneH + 6f
            val bottom = 36f + (li + 1) * laneH - 8f
            val path = Path()
            for (i in lane.levels.indices) {
                val y = (if (lane.levels[i]) top else bottom) * s
                val xa = (x0 + i * slotW) * s
                val xb = (x0 + (i + 1) * slotW) * s
                if (i == 0) path.moveTo(xa, y) else path.lineTo(xa, y)
                path.lineTo(xb, y)
            }
            drawPath(path, if (li % 2 == 0) ToolTeal else Live, style = Stroke(3f * s, join = StrokeJoin.Round))
            lbl(lane.name, 28f * s, ((top + bottom) / 2f + 4f) * s, 11f * s, ToolInk)
        }
        lbl(if (proto == 0) "write to device 0x48: START, address + W, ACK, data byte, ACK, STOP" else if (proto == 1) "SPI mode 0: data is sampled on the rising clock edge" else "8N1 frame: idle high, start bit low, 8 data bits LSB first, stop bit high", 310f * s, 224f * s, 10f * s, ToolMuted)
        lbl("0x" + byte.toString(16).uppercase().padStart(2, '0') + "   (" + byte.toString(2).padStart(8, '0') + ")", 310f * s, 242f * s, 11f * s, ToolInk)
    }

    SchTiles("Data byte" to "0x" + byte.toString(16).uppercase().padStart(2, '0'), "Frame time" to fmtT(frameTime), "Bits on the wire" to sig(frameBits))
    SchChips(speeds.map { fmtHz(it) }, speedIdx.coerceIn(0, 2)) { speedIdx = it }
    Text(if (proto == 2) "Baud rate" else "Clock speed", color = Brand.muted, fontSize = 11.sp)
    SchSlider("Data byte", "0x" + byte.toString(16).uppercase().padStart(2, '0') + " = $byte", data, 0f..255f, 1f) { data = it }
    if (proto == 0) {
        SchSlider("Pull-up resistor Rp", formatOhms(rp), rpExp, 3f..4.5f, 0.05f) { rpExp = it }
        SchSlider("Bus capacitance", "${cbPf.roundToInt()} pF", cbPf, 20f..400f, 10f) { cbPf = it }
        SchTiles("Rise time (0.85·Rp·Cb)" to sig(riseNs, 3) + " ns", "Limit at this speed" to sig(riseLimit) + " ns", "Bus timing" to if (riseOk) "OK" else "TOO SLOW")
        HintText(if (riseOk) "Rise time is within the I²C limit for this clock speed. The lines are open-drain, so the pull-up resistors are what pull each line high." else "The edges rise too slowly: lower Rp, shorten the wires or reduce the bus capacitance, or slow the clock. Do not go so low on Rp that a device cannot sink the current (about 3 mA).")
    } else HintText(if (proto == 1) "SPI uses separate clock, data in, data out and chip-select lines, so it is fast but needs more wires. The master drives the clock; the device answers on MISO while data goes out on MOSI." else "UART has no clock line, so both ends must agree on the baud rate. A frame is 1 start + 8 data + 1 stop = 10 bits; at ${fmtHz(speed)} one byte takes ${fmtT(frameTime)}. Cross TX to RX and share a ground.")
}

// =============================================================== Module 17: microcontroller timer and PWM

@Composable
internal fun McuTimerSim() {
    var prescalerIdx by remember { mutableStateOf(2) }
    var fromAdc by remember { mutableStateOf(true) }
    var ocrManual by remember { mutableStateOf(128f) }
    var potPos by remember { mutableStateOf(50f) }
    val prescalers = listOf(1, 8, 64, 256, 1024)
    val pre = prescalers[prescalerIdx]
    val fClk = 16e6
    val adc = (potPos / 100f * 1023f).roundToInt()
    val ocr = if (fromAdc) adc / 4 else ocrManual.roundToInt()
    val fPwm = fClk / (pre * 256.0)
    val tickUs = pre / 16.0
    val duty = ocr / 256.0
    val avg = duty * 5.0

    SchCanvas(620f / 235f) { s, clock ->
        // pot -> A0
        lbl("pot", 45f * s, 55f * s, 10f * s)
        wire(s, PartInk, 45f, 25f, 45f, 70f); lbl("5 V", 45f * s, 18f * s, 10f * s)
        rotate(90f, Offset(45f * s, 100f * s)) { symResistor(s, 45f, 100f, 30f) }
        wire(s, PartInk, 45f, 130f, 45f, 150f); symGround(s, 45f, 150f)
        wire(s, if (fromAdc) Live else PartInk, 60f, 100f, 120f, 100f)
        l(s, Red, 53f, 100f, 40f, 100f, 2f)
        // MCU
        symBlock(s, 120f, 20f, 290f, 195f, "")
        lbl("ATmega328P", 265f * s, 38f * s, 11f * s, ToolInk)
        listOf(Triple(135f, 55f, "ADC"), Triple(235f, 55f, "Timer0 / PWM"), Triple(135f, 130f, "CPU + Flash"), Triple(285f, 130f, "RAM · GPIO")).forEach { (x, y, t) ->
            val w = if (t.startsWith("Timer")) 160f else 95f
            drawRoundRect(Color.White, Offset(x * s, y * s), Size(w * s, 55f * s), CornerRadius(6f * s))
            drawRoundRect(PartInk, Offset(x * s, y * s), Size(w * s, 55f * s), CornerRadius(6f * s), style = Stroke(2f * s))
            lbl(t, (x + w / 2f) * s, (y + 32f) * s, 10f * s, ToolInk)
        }
        lbl("A0", 128f * s, 96f * s, 10f * s, ToolMuted, Paint.Align.RIGHT); lbl("D9/D6 ", 418f * s, 96f * s, 10f * s, ToolMuted)
        // output pin -> resistor -> LED
        val on = duty > 0.01
        wire(s, if (on) Live else PartInk, 410f, 85f, 440f, 85f)
        symResistor(s, 480f, 85f, 40f); lbl("330 Ω", 480f * s, 66f * s, 10f * s)
        wire(s, if (on) Live else PartInk, 520f, 85f, 570f, 85f, 570f, 95f)
        rotate(90f, Offset(570f * s, 125f * s)) { symDiode(s, 570f, 125f, 30f) }
        wire(s, PartInk, 570f, 155f, 570f, 180f); symGround(s, 570f, 180f)
        if (on) for (i in 3 downTo 1) drawCircle(Color(0xFFFACC15).copy(alpha = duty.toFloat() * 0.16f), (10f + i * 8f) * s, Offset(600f * s, 125f * s))
        drawCircle(Color(0xFFFACC15).copy(alpha = 0.15f + 0.85f * duty.toFloat()), 9f * s, Offset(600f * s, 125f * s))
        if (on) flow(s, (clock * 0.6f) % 1f, Live, 410f, 85f, 570f, 85f)
        lbl("analogRead → ${adc}", 70f * s, 120f * s, 9f * s, ToolMuted)
    }

    SchCanvas(620f / 240f) { s, clock ->
        plotBox(s, 56f, 12f, 540f, 110f)
        plotBox(s, 56f, 140f, 540f, 56f)
        val periods = 3
        // counter ramp 0..255 and the compare value
        plotCurve(s, 56f, 12f, 540f, 110f, ToolTeal, 3.5f) { u -> ((u * periods) % 1f) }
        val ocrY = 12f + 110f * (1f - ocr / 255f)
        dashed(s, Red, 56f, ocrY, 596f, ocrY); lbl("OCR = $ocr", 540f * s, (ocrY - 5f) * s, 10f * s, Red)
        val out = Path()
        val n = 300
        for (i in 0..n) {
            val u = i.toFloat() / n
            val high = ((u * periods) % 1f) < (ocr / 256f)
            val x = (56f + u * 540f) * s
            val y = (if (high) 150f else 190f) * s
            if (i == 0) out.moveTo(x, y) else out.lineTo(x, y)
        }
        drawPath(out, Live, style = Stroke(3.5f * s, join = StrokeJoin.Round))
        val cur = (clock * 0.35f) % 1f
        l(s, Grey, 56f + 540f * cur, 12f, 56f + 540f * cur, 196f, 1.5f)
        lbl("timer counter counts 0 → 255 then overflows", 250f * s, 135f * s, 10f * s, ToolTeal)
        lbl("PWM output pin", 130f * s, 210f * s, 10f * s, Live)
        lbl("3 PWM periods shown", 480f * s, 210f * s, 10f * s, ToolMuted)
    }

    SchTiles("PWM frequency" to fmtHz(fPwm), "Period" to fmtT(1.0 / fPwm), "Duty cycle" to "${sig(duty * 100, 3)} %")
    SchTiles("Average voltage" to volts(avg), "Timer tick" to fmtT(tickUs * 1e-6), "Overflow interrupt" to fmtHz(fPwm))
    SchChips(prescalers.map { "÷$it" }, prescalerIdx) { prescalerIdx = it }
    Text("Timer prescaler (16 MHz clock)", color = Brand.muted, fontSize = 11.sp)
    SchChips(listOf("OCR from analogRead ÷ 4", "OCR set by hand"), if (fromAdc) 0 else 1) { fromAdc = it == 0 }
    if (fromAdc) SchSlider("Potentiometer position", "${potPos.roundToInt()}%", potPos, 0f..100f, 1f) { potPos = it }
    else SchSlider("OCR compare value", "$ocr / 255", ocrManual, 0f..255f, 1f) { ocrManual = it }
    HintText("Fast PWM: f = f_clk ÷ (prescaler × 256). The 10-bit ADC result (0–1023) is shifted right by 2 to fit the 8-bit compare register (0–255), exactly as in the potentiometer lesson. A lower prescaler makes PWM faster; a higher one slows the timer and lets it count longer between ticks.")
    HintText("Arduino pins 5 and 6 run near 976 Hz (prescaler ÷64). Output high while the counter is below OCR (non-inverting mode).")
}
