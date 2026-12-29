package ng.eazylife.app

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/* Lessons 27–29: DAC and signal generation, electronics product design, applied project planning. */

private fun fe(x: Double, d: Int = 1) = String.format(java.util.Locale.US, "%.${d}f", x)

// =============================================================== Module 27: DAC, R-2R ladder and PWM filtering

private class PwmRun(val pwm: FloatArray, val out: FloatArray, val ripple: Double, val avg: Double)

private fun runPwmFilter(duty: Double, fPwm: Double, r: Double, c: Double): PwmRun {
    val perPeriod = 120
    val dt = 1.0 / fPwm / perPeriod
    val total = perPeriod * 400
    var v = 0.0
    val show = perPeriod * 6
    val pw = FloatArray(show); val ou = FloatArray(show)
    var lo = 1e9; var hi = -1e9; var sum = 0.0; var count = 0
    val a = dt / (r * c)
    for (i in 0 until total) {
        val phase = (i % perPeriod).toDouble() / perPeriod
        val vin = if (phase < duty) 5.0 else 0.0
        v += (vin - v) * min(1.0, a)
        val fromEnd = total - 1 - i
        if (fromEnd < show) {
            val k = show - 1 - fromEnd
            pw[k] = vin.toFloat(); ou[k] = v.toFloat()
            lo = min(lo, v); hi = max(hi, v); sum += v; count++
        }
    }
    return PwmRun(pw, ou, hi - lo, sum / count)
}

@Composable
internal fun DacSim() {
    // -------- resolution of a DAC building a sine wave
    var bitsIdx by remember { mutableStateOf(1) }
    var vrefIdx by remember { mutableStateOf(1) }
    var samples by remember { mutableStateOf(24f) }
    val bitsList = listOf(3, 4, 6, 8)
    val nBits = bitsList[bitsIdx]
    val vref = if (vrefIdx == 0) 3.3 else 5.0
    val levels = (1 shl nBits)
    val lsb = vref / levels
    val sqnr = 6.02 * nBits + 1.76
    val ns = samples.roundToInt()

    Text("DAC resolution: building a sine wave from steps", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 220f)) {
        val s = size.width / 620f
        plotBox(s, 56f, 10f, 540f, 170f)
        fun yOf(x: Double) = (10.0 + 170.0 * (1.0 - x)).toFloat()
        val ideal = Path(); val stairs = Path()
        for (i in 0..300) {
            val u = i / 300.0
            val x = 0.5 + 0.5 * sin(2.0 * PI * 2.0 * u)
            val px = ((56.0 + 540.0 * u) * s).toFloat()
            if (i == 0) ideal.moveTo(px, yOf(x) * s) else ideal.lineTo(px, yOf(x) * s)
        }
        drawPath(ideal, Color(0xFFCBD5D1), style = Stroke(2f * s))
        for (k in 0 until ns * 2) {
            val ts = k.toDouble() / ns / 2.0
            val te = (k + 1).toDouble() / ns / 2.0
            val xv = 0.5 + 0.5 * sin(2.0 * PI * 2.0 * ts)
            val q = Math.round(xv * (levels - 1)) / (levels - 1).toDouble()
            val xa = ((56.0 + 540.0 * ts) * s).toFloat(); val xb = ((56.0 + 540.0 * te) * s).toFloat()
            if (k == 0) stairs.moveTo(xa, yOf(q) * s) else stairs.lineTo(xa, yOf(q) * s)
            stairs.lineTo(xb, yOf(q) * s)
        }
        drawPath(stairs, ToolTeal, style = Stroke(3.2f * s, join = StrokeJoin.Round))
        lbl("ideal sine", 110f * s, 204f * s, 10f * s, ToolMuted); lbl("DAC output (staircase)", 250f * s, 204f * s, 10f * s, ToolTeal)
        lbl("${fe(vref, 1)} V", 34f * s, 20f * s, 10f * s); lbl("0 V", 34f * s, 182f * s, 10f * s)
        lbl("2 cycles of the wave", 520f * s, 204f * s, 10f * s)
    }
    SchTiles("Steps (levels)" to "$levels", "Smallest step (1 LSB)" to if (lsb < 0.1) "${fe(lsb * 1000, 1)} mV" else "${fe(lsb, 2)} V", "Ideal signal-to-noise" to "${fe(sqnr, 0)} dB")
    SchChips(bitsList.map { "$it-bit" }, bitsIdx) { bitsIdx = it }
    SchChips(listOf("Vref 3.3 V", "Vref 5 V"), vrefIdx) { vrefIdx = it }
    SchSlider("Samples per cycle", "$ns", samples, 8f..64f, 4f) { samples = it }
    HintText("An N-bit DAC can output 2^N different levels, spaced one LSB = Vref ÷ 2^N apart. More bits make a smoother, more accurate wave: each extra bit adds about 6 dB of signal-to-noise ratio. More samples per cycle make the steps narrower in time, but a real DAC also needs a low-pass (reconstruction) filter to remove them.")

    // -------- R-2R ladder
    val bits = remember { mutableStateListOf(true, false, true, true) } // B3 B2 B1 B0 -> 1011 = 11
    val code = (if (bits[0]) 8 else 0) + (if (bits[1]) 4 else 0) + (if (bits[2]) 2 else 0) + (if (bits[3]) 1 else 0)
    val vout = vref * code / 16.0
    Text("R-2R ladder: a DAC from only two resistor values", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 250f)) {
        val s = size.width / 620f
        val xs = listOf(150f, 280f, 410f, 540f) // LSB (B0) on the left, MSB (B3) next to the output
        // main rail and series R resistors
        wire(s, PartInk, 90f, 130f, 150f, 130f)
        for (i in 0..2) {
            val mid = (xs[i] + xs[i + 1]) / 2f
            wire(s, PartInk, xs[i], 130f, mid - 40f, 130f); symResistor(s, mid, 130f, 40f); wire(s, PartInk, mid + 40f, 130f, xs[i + 1], 130f)
            lbl("R", mid * s, 112f * s, 11f * s, ToolMuted)
        }
        wire(s, PartInk, 540f, 130f, 590f, 130f)
        // termination 2R to ground
        wire(s, PartInk, 90f, 130f, 90f, 147f)
        rotate(90f, Offset(90f * s, 175f * s)) { symResistor(s, 90f, 175f, 28f) }
        wire(s, PartInk, 90f, 203f, 90f, 205f); symGround(s, 90f, 205f)
        lbl("2R", 62f * s, 179f * s, 10f * s, ToolMuted)
        for (i in 0..3) {
            val on = bits[3 - i]
            val x = xs[i]
            wire(s, if (on) Live else PartInk, x, 56f, x, 67f)
            rotate(90f, Offset(x * s, 95f * s)) { symResistor(s, x, 95f, 28f) }
            wire(s, PartInk, x, 123f, x, 130f)
            drawCircle(PartInk, 4f * s, Offset(x * s, 130f * s))
            drawRoundRect(if (on) Color(0xFFFEF3C7) else Color.White, Offset((x - 30f) * s, 22f * s), Size(60f * s, 34f * s), CornerRadius(6f * s))
            drawRoundRect(if (on) Live else PartInk, Offset((x - 30f) * s, 22f * s), Size(60f * s, 34f * s), CornerRadius(6f * s), style = Stroke(2.5f * s))
            lbl("B$i", x * s, 37f * s, 11f * s, ToolInk)
            lbl(if (on) "${fe(vref, 1)} V" else "0 V", x * s, 51f * s, 10f * s, if (on) Live else ToolMuted)
            lbl("2R", (x + 32f) * s, 99f * s, 10f * s, ToolMuted, Paint.Align.LEFT)
        }
        drawCircle(Color.White, 18f * s, Offset(590f * s, 175f * s)); drawCircle(PartInk, 18f * s, Offset(590f * s, 175f * s), style = Stroke(3f * s))
        lbl("V", 590f * s, 180f * s, 14f * s, PartInk); wire(s, Live, 590f, 130f, 590f, 157f)
        lbl("Vout = ${fe(vout, 2)} V", 560f * s, 218f * s, 12f * s, ToolTeal)
        lbl("LSB end", 150f * s, 150f * s, 10f * s, ToolMuted); lbl("MSB end", 540f * s, 150f * s, 10f * s, ToolMuted)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 0..3) FilterChip(selected = bits[i], onClick = { bits[i] = !bits[i] }, label = { Text("B${3 - i} = ${if (bits[i]) 1 else 0}") })
    }
    SchTiles("Binary code" to bits.joinToString("") { if (it) "1" else "0" }, "Decimal" to "$code of 15", "Output voltage" to "${fe(vout, 3)} V")
    HintText("In an R-2R ladder every bit contributes half as much as the bit above it, because the network divides the current by two at each node. Vout = Vref × code ÷ 16. It needs only two resistor values, but those must be well matched: a 1% error in the MSB resistors is a large error in the output.")

    // -------- PWM + RC low-pass
    var dutyPct by remember { mutableStateOf(40f) }
    var fIdx by remember { mutableStateOf(1) }
    var rExp by remember { mutableStateOf(4f) }
    var cExp by remember { mutableStateOf(-6f) }
    val fList = listOf(490.0, 980.0, 3900.0, 31_000.0)
    val fPwm = fList[fIdx]
    val rVal = 10.0.pow(rExp.toDouble()); val cVal = 10.0.pow(cExp.toDouble())
    val duty = dutyPct / 100.0
    val run = remember(dutyPct, fIdx, rExp, cExp) { runPwmFilter(duty, fPwm, rVal, cVal) }
    val fc = 1.0 / (2.0 * PI * rVal * cVal)
    Text("A cheap DAC: PWM through an RC filter", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 210f)) {
        val s = size.width / 620f
        plotBox(s, 56f, 10f, 540f, 150f)
        fun y(v: Double) = (10.0 + 150.0 * (1.0 - v / 5.5)).toFloat()
        val pp = Path(); val op = Path()
        for (i in run.pwm.indices) {
            val x = ((56.0 + 540.0 * i / (run.pwm.size - 1)) * s).toFloat()
            if (i == 0) { pp.moveTo(x, y(run.pwm[i].toDouble()) * s); op.moveTo(x, y(run.out[i].toDouble()) * s) } else { pp.lineTo(x, y(run.pwm[i].toDouble()) * s); op.lineTo(x, y(run.out[i].toDouble()) * s) }
        }
        drawPath(pp, Color(0xFFCBD5D1), style = Stroke(2f * s, join = StrokeJoin.Round))
        drawPath(op, ToolTeal, style = Stroke(3.8f * s, join = StrokeJoin.Round))
        dashed(s, Live, 56f, y(duty * 5.0), 596f, y(duty * 5.0)); lbl("average ${fe(duty * 5.0, 2)} V", 520f * s, (y(duty * 5.0) - 5f) * s, 10f * s, Live)
        lbl("PWM signal (0 or 5 V)", 130f * s, 184f * s, 10f * s, ToolMuted); lbl("filtered output", 280f * s, 184f * s, 10f * s, ToolTeal); lbl("6 PWM periods", 520f * s, 184f * s, 10f * s)
        lbl("5 V", 36f * s, 22f * s, 10f * s); lbl("0 V", 36f * s, 162f * s, 10f * s)
    }
    SchTiles("Filter cut-off fc" to if (fc >= 1000) "${fe(fc / 1000, 2)} kHz" else "${fe(fc, 1)} Hz", "Output ripple" to "${fe(run.ripple * 1000, 0)} mV p-p", "Average output" to "${fe(run.avg, 2)} V")
    SchChips(fList.map { if (it >= 1000) "${fe(it / 1000, 0)} kHz" else "${it.roundToInt()} Hz" }, fIdx) { fIdx = it }
    SchSlider("PWM duty cycle", "${dutyPct.roundToInt()} %", dutyPct, 5f..95f, 5f) { dutyPct = it }
    SchSlider("Filter resistor", formatOhms(rVal), rExp, 3f..5f, 0.05f) { rExp = it }
    SchSlider("Filter capacitor", fmtF(cVal), cExp, -8f..-4f, 0.05f) { cExp = it }
    HintText("The filter averages the PWM, so the output voltage ≈ duty × 5 V. The cut-off fc = 1 ÷ (2πRC) must be far below the PWM frequency or large ripple gets through. But a lower fc also makes the output respond more slowly to changes (settling takes about 5RC).")
}

// =============================================================== Module 28: product design trade-offs and verification

private class Mcu(val name: String, val awakeMa: Double, val awakeS: Double, val sleepUa: Double, val cost: Double, val note: String)
private class SensorOpt(val name: String, val ma: Double, val cost: Double)
private class Batt(val name: String, val mah: Double, val cost: Double, val maxMa: Double)

@Composable
internal fun ProductDesignSim() {
    val mcus = listOf(
        Mcu("ATmega328P + display", 12.0, 0.2, 5.0, 2.0, "no wireless: readings stay on the device"),
        Mcu("ESP32 (Wi-Fi)", 90.0, 3.0, 20.0, 4.0, "sends over Wi-Fi: high awake current"),
        Mcu("nRF52 (Bluetooth LE)", 8.0, 0.5, 3.0, 4.5, "short range, very low power"),
        Mcu("ATmega328P + LoRa", 40.0, 0.8, 10.0, 8.0, "long range, low data rate")
    )
    val sensors = listOf(SensorOpt("DHT22", 1.5, 4.0), SensorOpt("BME280", 0.7, 3.5), SensorOpt("NTC thermistor", 0.3, 0.4))
    val batts = listOf(Batt("18650 Li-ion 2500 mAh", 2500.0, 3.0, 3000.0), Batt("1000 mAh LiPo", 1000.0, 4.0, 1000.0), Batt("CR2032 coin cell 220 mAh", 220.0, 0.5, 15.0))
    var mcuIdx by remember { mutableStateOf(2) }
    var sensIdx by remember { mutableStateOf(1) }
    var battIdx by remember { mutableStateOf(0) }
    var intervalExp by remember { mutableStateOf(2.5f) }
    var targetDays by remember { mutableStateOf(180f) }
    var budget by remember { mutableStateOf(20f) }
    val m = mcus[mcuIdx]; val se = sensors[sensIdx]; val b = batts[battIdx]
    val interval = 10.0.pow(intervalExp.toDouble())
    val awakeT = min(m.awakeS, interval)
    val awakeMa = m.awakeMa + se.ma
    val avgMa = (awakeMa * awakeT + m.sleepUa / 1000.0 * (interval - awakeT)) / interval
    val days = b.mah * 0.85 / avgMa / 24.0
    val bom = m.cost + se.cost + b.cost + 3.0
    val peakOk = awakeMa <= b.maxMa
    val lifeOk = days >= targetDays
    val costOk = bom <= budget
    val allOk = peakOk && lifeOk && costOk

    Text("Design trade-offs for a battery-powered temperature logger", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 175f)) {
        val s = size.width / 620f
        fun box(x: Float, w: Float, title: String, sub: String, ok: Boolean) {
            drawRoundRect(if (ok) Color(0xFFDDF1EA) else Color(0xFFFEE2E2), Offset(x * s, 40f * s), Size(w * s, 80f * s), CornerRadius(10f * s))
            drawRoundRect(if (ok) PartInk else Red, Offset(x * s, 40f * s), Size(w * s, 80f * s), CornerRadius(10f * s), style = Stroke(3f * s))
            lbl(title, (x + w / 2f) * s, 74f * s, 11f * s, ToolInk); lbl(sub, (x + w / 2f) * s, 94f * s, 9f * s, ToolMuted)
        }
        box(20f, 130f, "Sensor", se.name, true)
        box(210f, 160f, "Controller + radio", m.name, true)
        box(430f, 170f, "Battery", b.name, peakOk)
        wire(s, PartInk, 150f, 80f, 210f, 80f); wire(s, PartInk, 370f, 80f, 430f, 80f)
        lbl("power", 400f * s, 70f * s, 9f * s, ToolMuted); lbl("readings", 180f * s, 70f * s, 9f * s, ToolMuted)
        lbl("${fe(avgMa, 3)} mA average draw", 310f * s, 150f * s, 12f * s, if (lifeOk) ToolTeal else Red)
    }
    SchTiles("Battery life" to if (days >= 365) "${fe(days / 365, 1)} years" else "${fe(days, 0)} days", "Parts cost (est.)" to "$${fe(bom, 1)}", "Peak draw" to "${fe(awakeMa, 1)} mA")
    Text(if (allOk) "All requirements are met." else "Not yet: " + listOfNotNull(if (!lifeOk) "battery life is below the target" else null, if (!costOk) "cost is over budget" else null, if (!peakOk) "the battery cannot supply the peak current" else null).joinToString(", ") + ".", color = if (allOk) Brand.teal else Red, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    SchChips(mcus.map { it.name.substringBefore(" +").substringBefore(" (") }, mcuIdx) { mcuIdx = it }
    Text("Controller and radio", color = Brand.muted, fontSize = 11.sp)
    SchChips(sensors.map { it.name }, sensIdx) { sensIdx = it }
    Text("Sensor", color = Brand.muted, fontSize = 11.sp)
    SchChips(listOf("18650", "LiPo 1000", "CR2032"), battIdx) { battIdx = it }
    Text("Battery", color = Brand.muted, fontSize = 11.sp)
    SchSlider("Time between readings", if (interval >= 3600) "${fe(interval / 3600, 1)} h" else if (interval >= 60) "${fe(interval / 60, 1)} min" else "${fe(interval, 0)} s", intervalExp, 1f..4f, 0.05f) { intervalExp = it }
    SchSlider("Requirement: battery life", "${targetDays.roundToInt()} days", targetDays, 30f..730f, 10f) { targetDays = it }
    SchSlider("Requirement: parts budget", "$${budget.roundToInt()}", budget, 5f..40f, 1f) { budget = it }
    HintText("${m.name}: ${m.note}. Average current = (awake current × awake time + sleep current × sleep time) ÷ interval, and usable battery capacity is taken as 85%. Prices are illustrative round numbers (plus $3 for PCB, passives and enclosure), not quotes.")
    HintText("A coin cell is cheap but can only supply about 15 mA, so a Wi-Fi radio would brown out. Good design means writing the requirements first, then choosing parts and a wake-up interval that meet them, and testing to confirm.")

    // -------- verification checklist
    val reqs = listOf(
        "R1  Battery life meets the target" to "Measure sleep and awake current with a multimeter, then calculate",
        "R2  Temperature accurate to ±1 °C" to "Compare with a reference thermometer at three points",
        "R3  Reading transmitted successfully" to "Log 100 transmissions and count the lost ones",
        "R4  Survives a 1 m drop" to "Drop it ten times onto a hard floor and re-test",
        "R5  Works from 0 to 50 °C" to "Test in a fridge and in a warm place",
        "R6  Nothing gets hot in a fault" to "Short the supply through a fuse and watch the temperature"
    )
    val passed = remember { mutableStateListOf(false, false, false, false, false, false) }
    Text("Verification: every requirement needs a test", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    reqs.forEachIndexed { i, (req, how) ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = passed[i], onCheckedChange = { passed[i] = it })
            androidx.compose.foundation.layout.Column {
                Text(req, color = Brand.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(how, color = Brand.muted, fontSize = 11.sp)
            }
        }
    }
    val doneN = passed.count { it }
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 18f)) {
        val s = size.width / 620f
        drawRoundRect(Color(0xFFD4E1DC), Offset(0f, 4f * s), Size(620f * s, 10f * s), CornerRadius(5f * s))
        if (doneN > 0) drawRoundRect(ToolTeal, Offset(0f, 4f * s), Size(620f * s * doneN / 6f, 10f * s), CornerRadius(5f * s))
    }
    HintText(if (doneN == 6) "All six requirements are verified with a test. The design is ready for a pilot batch." else "$doneN of 6 requirements verified. A requirement without a test result is only a wish.")
}

// =============================================================== Module 29: applied project planner

private class Project(val name: String, val inputs: List<String>, val brain: String, val outputs: List<String>, val stages: List<Pair<String, Int>>, val parts: List<Pair<String, Double>>, val evidence: List<String>)

@Composable
internal fun ProjectPlannerSim() {
    ProjectSimPlayground()
    HintText("Next, plan the build: estimate hours, calendar time and parts cost, then tick off the evidence you will collect.")
    ProjectBuildPlanner()
}

@Composable
private fun ProjectBuildPlanner() {
    val projects = listOf(
        Project(
            "Smart plant monitor", listOf("Soil moisture sensor", "Temperature sensor"), "Arduino / ESP32", listOf("Water pump", "Status LED"),
            listOf("Requirements and block diagram" to 2, "Breadboard the sensors" to 4, "Write and test firmware" to 6, "Build the pump driver" to 4, "Perfboard or PCB" to 5, "Enclosure and waterproofing" to 4, "Field test over a week" to 8),
            listOf("Arduino or ESP32 board" to 8.0, "Soil moisture sensor" to 2.0, "Temperature sensor" to 1.5, "Pump and relay or MOSFET" to 6.0, "Power supply" to 5.0, "Enclosure and wiring" to 6.0),
            listOf("Moisture readings match a manual check at 3 levels", "Pump starts and stops at the thresholds", "Runs a week with no false watering")
        ),
        Project(
            "Obstacle-avoiding robot", listOf("Ultrasonic sensor", "Line or bump sensor"), "Arduino Uno", listOf("Two DC motors", "Buzzer"),
            listOf("Requirements and block diagram" to 2, "Chassis and motor mounting" to 5, "Motor driver wiring" to 4, "Sensor integration" to 5, "Avoidance firmware" to 8, "Power and wiring clean-up" to 4, "Arena testing" to 8),
            listOf("Arduino Uno" to 10.0, "Chassis, wheels, 2 motors" to 12.0, "H-bridge motor driver" to 4.0, "Ultrasonic sensor" to 2.5, "Battery pack" to 7.0, "Wiring and switch" to 4.0),
            listOf("Stops before a wall from 30 cm", "Turns away in 10 out of 10 trials", "Runs 10 minutes without a reset")
        ),
        Project(
            "Home security alarm", listOf("PIR motion sensor", "Door contact"), "Arduino Nano", listOf("Siren", "Keypad and LCD"),
            listOf("Requirements and block diagram" to 2, "Sensor breadboard" to 3, "Keypad and LCD interface" to 6, "Alarm state machine firmware" to 8, "Siren driver and power" to 4, "Enclosure and mounting" to 4, "False-alarm test" to 8),
            listOf("Arduino Nano" to 6.0, "PIR sensor" to 2.0, "Door switch" to 1.0, "Keypad and LCD" to 7.0, "Siren and driver" to 5.0, "Power supply and backup" to 9.0),
            listOf("Correct code disarms every time", "Triggers on motion within 5 s", "No false alarms overnight")
        ),
        Project(
            "Weather station", listOf("Temperature and humidity", "Pressure sensor"), "ESP32", listOf("Display", "Wi-Fi data upload"),
            listOf("Requirements and block diagram" to 2, "Sensors on I²C bus" to 4, "Display and data logging" to 6, "Wi-Fi upload firmware" to 6, "Solar or battery power" to 6, "Weatherproof housing" to 6, "One-week outdoor test" to 10),
            listOf("ESP32 board" to 8.0, "BME280 sensor" to 4.0, "OLED display" to 4.0, "Solar panel and charger" to 14.0, "Weatherproof box" to 8.0, "Cables and connectors" to 4.0),
            listOf("Readings agree with a reference within 1 °C", "Uploads every 10 minutes for 24 h", "Survives rain with no moisture inside")
        )
    )
    var pIdx by remember { mutableStateOf(0) }
    var skill by remember { mutableStateOf(1) }
    var weekly by remember { mutableStateOf(8f) }
    val proj = projects[pIdx]
    val factor = listOf(1.6, 1.0, 0.7)[skill]
    val hours = proj.stages.map { it.second * factor }
    val total = hours.sum()
    val weeks = total / weekly
    val cost = proj.parts.sumOf { it.second }
    val done = remember { mutableStateListOf(false, false, false) }

    Text("Plan an applied electronics project", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    SchChips(projects.map { it.name.substringBefore(" ") }, pIdx) { pIdx = it; for (i in 0..2) done[i] = false }
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 150f)) {
        val s = size.width / 620f
        fun blockBox(x: Float, y: Float, w: Float, h: Float, text: String, fill: Color) {
            drawRoundRect(fill, Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(8f * s))
            drawRoundRect(PartInk, Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(8f * s), style = Stroke(2.5f * s))
            lbl(text, (x + w / 2f) * s, (y + h / 2f + 4f) * s, 10f * s, ToolInk)
        }
        proj.inputs.forEachIndexed { i, t -> blockBox(20f, 20f + i * 58f, 170f, 44f, t, Color(0xFFFEF3C7)); wire(s, PartInk, 190f, 42f + i * 58f, 245f, 75f) }
        blockBox(245f, 45f, 130f, 60f, proj.brain, Color(0xFFDDF1EA))
        proj.outputs.forEachIndexed { i, t -> blockBox(430f, 20f + i * 58f, 170f, 44f, t, Color(0xFFDBEAFE)); wire(s, PartInk, 375f, 75f, 430f, 42f + i * 58f) }
    }

    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 230f)) {
        val s = size.width / 620f
        val left = 20f; val w = 580f
        var x = left
        val palette = listOf(ToolTeal, Live, Blue, Color(0xFF7C3AED), Color(0xFFDC2626), Color(0xFF16A34A), Color(0xFF0EA5E9))
        proj.stages.forEachIndexed { i, st ->
            val wd = (hours[i] / total * w).toFloat()
            val y = 20f + i * 26f
            drawRoundRect(palette[i % palette.size], Offset(x * s, y * s), Size(wd * s, 20f * s), CornerRadius(4f * s))
            lbl("${i + 1}", (x + 8f) * s, (y + 15f) * s, 11f * s, Color.White)
            x += wd
        }
        lbl("stages run in order along one timeline: total ${fe(total, 0)} hours", 310f * s, 214f * s, 10f * s, ToolMuted)
    }
    proj.stages.forEachIndexed { i, st -> Text("${i + 1}. ${st.first} — ${fe(hours[i], 0)} h", color = Brand.ink, fontSize = 12.sp) }
    SchTiles("Build time" to "${fe(total, 0)} hours", "Calendar time" to "${fe(weeks, 1)} weeks", "Parts cost (est.)" to "$${fe(cost, 0)}")
    SchChips(listOf("Beginner (×1.6)", "Intermediate", "Experienced (×0.7)"), skill) { skill = it }
    SchSlider("Hours available per week", "${weekly.roundToInt()} h", weekly, 2f..20f, 1f) { weekly = it }

    Text("Test evidence to collect", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    proj.evidence.forEachIndexed { i, e ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = done[i], onCheckedChange = { done[i] = it })
            Text(e, color = Brand.ink, fontSize = 12.sp)
        }
    }
    val doneCount = done.count { it }
    HintText(if (doneCount == 3) "All test evidence is in: photos, measurements and a short log make this a finished project you can show others." else "$doneCount of 3 tests recorded. A finished project has evidence, not just a working demo.")
    HintText("Parts costs and hours are rough planning figures. Real projects overrun, so add a margin, build and test one block at a time, and keep notes as you go. Start from the requirements and block diagram, and test each stage before adding the next.")
}
