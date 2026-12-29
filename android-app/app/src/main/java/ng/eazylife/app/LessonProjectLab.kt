package ng.eazylife.app

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/*
 * Lesson 29 project simulation playground: six project circuits drawn as real schematics with
 * animated current flow, a behavioural model for each, sliders and fault injection.
 * These are simplified teaching models (not SPICE or hardware emulation).
 * Entry point: ProjectSimPlayground(), called from ProjectPlannerSim() in LessonSchematicSimsE.kt.
 */

private val PlGreen = Color(0xFF16A34A)
private fun plf(x: Float, d: Int = 1) = String.format(java.util.Locale.US, "%.${d}f", x)

// =============================================================== shared infrastructure

private class PlTrace(val n: Int = 160) {
    val a = FloatArray(n)
    val b = FloatArray(n)
    private var acc = 0f
    fun fill(x: Float, y: Float) { a.fill(x); b.fill(y); acc = 0f }
    fun tick(dt: Float, per: Float, x: Float, y: Float) {
        acc += dt
        if (acc >= per) {
            acc -= per
            for (i in 0 until n - 1) { a[i] = a[i + 1]; b[i] = b[i + 1] }
            a[n - 1] = x; b[n - 1] = y
        }
    }
}

/** Runs [step] once per frame while [running]; the returned frame counter makes callers redraw. */
@Composable
private fun plFrames(running: Boolean, step: (Float) -> Unit): Int {
    val tick = remember { mutableStateOf(0) }
    val stepNow by rememberUpdatedState(step)
    LaunchedEffect(running) {
        if (running) {
            var last = 0L
            while (true) withFrameNanos { now ->
                if (last != 0L) {
                    stepNow(min((now - last) / 1_000_000_000f, 0.05f))
                    tick.value = tick.value + 1
                }
                last = now
            }
        }
    }
    return tick.value
}

@Composable
private fun PlCanvas(aspect: Float, frame: Int, draw: DrawScope.(Float, Float) -> Unit) {
    val clock = rememberSchClock()
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(aspect)) { if (frame >= 0) this.draw(size.width / 620f, clock.t) }
}

@Composable
private fun PlControls(run: Boolean, onToggle: () -> Unit, onReset: () -> Unit) {
    Row {
        TextButton(onClick = onToggle) { Text(if (run) "Pause" else "Run") }
        TextButton(onClick = onReset) { Text("Reset") }
    }
}

@Composable
private fun PlVerdict(ok: Boolean, good: String, bad: String) =
    Text(if (ok) "PASS · $good" else "CHECK · $bad", color = if (ok) PlGreen else Red, fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 17.sp)

private fun DrawScope.plBlk(s: Float, x: Float, y: Float, w: Float, h: Float, t: String, fill: Color = Color(0xFFDDF1EA)) {
    drawRoundRect(fill, Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(7f * s))
    drawRoundRect(PartInk, Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(7f * s), style = Stroke(2.5f * s))
    lbl(t, (x + w / 2f) * s, (y + h / 2f + 4f) * s, 11f * s, PartInk)
}

private fun DrawScope.plPlot(s: Float, y: Float, h: Float, tr: PlTrace, lo: Float, hi: Float, label: String, ca: Color, cb: Color) {
    plotBox(s, 20f, y, 580f, h)
    val span = hi - lo
    plotCurve(s, 20f, y, 580f, h, cb, 2.5f) { u -> (tr.b[(u * (tr.n - 1)).toInt()] - lo) / span }
    plotCurve(s, 20f, y, 580f, h, ca) { u -> (tr.a[(u * (tr.n - 1)).toInt()] - lo) / span }
    lbl(plf(hi, 0), 26f * s, (y + 12f) * s, 9f * s, ToolMuted, Paint.Align.LEFT)
    lbl(plf(lo, 0), 26f * s, (y + h - 5f) * s, 9f * s, ToolMuted, Paint.Align.LEFT)
    lbl(label, 596f * s, (y + 12f) * s, 9f * s, ToolMuted, Paint.Align.RIGHT)
}

/** Resistor, N-channel switch, motor/pump load and flyback diode, fed from the MCU pin at (365, 110). */
private fun DrawScope.plLowSide(s: Float, t: Float, on: Boolean, load: String) {
    wire(s, PartInk, 365f, 110f, 385f, 110f)
    symResistor(s, 410f, 110f, 25f)
    wire(s, PartInk, 435f, 110f, 455f, 110f)
    symNpn(s, 500f, 110f, on)
    wire(s, PartInk, 522f, 60f, 522f, 46f)
    symMotor(s, 522f, 30f)
    wire(s, PartInk, 522f, 14f, 522f, 8f, 575f, 8f, 575f, 12f)
    wire(s, PartInk, 575f, 56f, 575f, 60f, 522f, 60f)
    rotate(-90f, Offset(575f * s, 34f * s)) { symDiode(s, 575f, 34f, 22f) }
    symGround(s, 522f, 160f)
    lbl("R 220 Ω", 410f * s, 92f * s, 9f * s, PartInk)
    lbl("Q1", 470f * s, 80f * s, 10f * s, PartInk)
    lbl(load, 488f * s, 34f * s, 10f * s, PartInk)
    lbl("D1", 598f * s, 38f * s, 10f * s, PartInk)
    lbl("+V (own supply)", 575f * s, 78f * s, 8f * s, ToolMuted)
    if (on) flow(s, t * 0.6f, Live, 575f, 8f, 522f, 8f, 522f, 60f, 522f, 160f)
}

// =============================================================== playground shell

@Composable
internal fun ProjectSimPlayground() {
    val names = listOf("Room fan", "Tank", "Rover", "Motor PI", "IoT link", "Test station")
    var sel by remember { mutableStateOf(0) }
    Text("Project simulation playground", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    HintText("Pick a project. Each shows its circuit with live current flow, a behaviour model you can push with sliders, and fault injection. Press Run, change something and watch how the system responds.")
    Row(Modifier.horizontalScroll(rememberScrollState())) { SchChips(names, sel) { sel = it } }
    when (sel) {
        0 -> PlRoomSim()
        1 -> PlTankSim()
        2 -> PlRoverSim()
        3 -> PlMotorSim()
        4 -> PlIotSim()
        else -> PlBenchSim()
    }
    HintText("Simplified behaviour models, not SPICE or hardware emulators. Use them to build intuition, then confirm with real measurements. Keep real builds extra-low-voltage, use rated drivers, fuses and flyback protection, and never connect mains.")
}

// =============================================================== 1. room monitor + fan

private class PlRoom {
    var temp = 30f
    var pwm = 0f
    val tr = PlTrace().also { it.fill(30f, 29f) }
    fun reset() { temp = 30f; pwm = 0f; tr.fill(30f, 29f) }
}

@Composable
private fun PlRoomSim() {
    val m = remember { PlRoom() }
    var run by remember { mutableStateOf(true) }
    var amb by remember { mutableStateOf(34f) }
    var sp by remember { mutableStateOf(29f) }
    var mode by remember { mutableStateOf(0) }
    val f = plFrames(run) { dt ->
        m.pwm = if (mode == 1) 0f else ((m.temp - sp) * 35f).coerceIn(0f, 255f)
        m.temp += dt * 8f * (0.012f * (amb + 4f - m.temp) - 0.05f * (m.pwm / 255f) * (m.temp - (amb - 6f)))
        m.tr.tick(dt, 0.1f, m.temp, sp)
    }
    HintText("Try: raise the outdoor temperature until the fan saturates, then unplug the sensor.")
    PlCanvas(620f / 230f, f) { s, t ->
        val ok = mode == 0
        plBlk(s, 255f, 40f, 110f, 150f, "ARDUINO")
        plBlk(s, 25f, 14f, 120f, 50f, "DHT11", Color(0xFFFEF3C7))
        wire(s, PartInk, 145f, 40f, 200f, 40f, 200f, 60f, 255f, 60f)
        if (ok) flow(s, t * 0.4f, Blue, 145f, 40f, 200f, 40f, 200f, 60f, 255f, 60f)
        lbl("5V · GND", 85f * s, 78f * s, 9f * s, ToolMuted)
        lbl("D2", 272f * s, 64f * s, 9f * s, PartInk)
        // LDR divider into A0
        lbl("5V", 80f * s, 100f * s, 9f * s, PartInk)
        wire(s, PartInk, 80f, 104f, 80f, 114f)
        rotate(90f, Offset(80f * s, 132f * s)) { symResistor(s, 80f, 132f, 18f) }
        wire(s, PartInk, 80f, 150f, 80f, 164f)
        rotate(90f, Offset(80f * s, 182f * s)) { symResistor(s, 80f, 182f, 18f, Live) }
        symGround(s, 80f, 200f)
        wire(s, PartInk, 80f, 150f, 255f, 150f)
        drawCircle(PartInk, 4f * s, Offset(80f * s, 150f * s))
        lbl("10 kΩ", 112f * s, 136f * s, 9f * s, PartInk)
        lbl("LDR", 108f * s, 186f * s, 9f * s, PartInk)
        lbl("A0", 272f * s, 154f * s, 9f * s, PartInk)
        lbl("D9 PWM", 340f * s, 100f * s, 9f * s, PartInk)
        plLowSide(s, t, m.pwm > 20f, "FAN")
    }
    PlCanvas(620f / 120f, f) { s, _ -> plPlot(s, 6f, 108f, m.tr, 20f, 45f, "room °C (teal) · setpoint (grey)", ToolTeal, Grey) }
    PlControls(run, { run = !run }) { m.reset(); run = true }
    SchChips(listOf("Normal", "Sensor unplugged"), mode) { mode = it }
    SchSlider("Outdoor temperature", "${plf(amb, 0)} °C", amb, 26f..42f, 1f) { amb = it }
    SchSlider("Fan setpoint", "${plf(sp, 0)} °C", sp, 24f..32f, 1f) { sp = it }
    SchTiles("Sensor" to (if (mode == 1) "NaN" else "${plf(m.temp)} °C"), "Fan PWM" to "${m.pwm.roundToInt()}/255", "Fan" to (if (m.pwm > 20f) "ON" else "IDLE"))
    PlVerdict(mode == 0 && abs(m.temp - sp) <= 3f, "Room held within 3 °C of the setpoint.", if (mode == 1) "Sensor fault: the firmware turns the fan off and the room keeps heating. Choose the fail-safe on purpose." else "More than 3 °C off. A proportional-only controller leaves an offset when the fan saturates.")
}

// =============================================================== 2. tank-level monitor

private class PlTank {
    var level = 40f
    var meas = 40f
    var pump = false
    var cycles = 0
    var tt = 0f
    val tr = PlTrace().also { it.fill(40f, 40f) }
    fun reset() { level = 40f; meas = 40f; pump = false; cycles = 0; tt = 0f; tr.fill(40f, 40f) }
}

@Composable
private fun PlTankSim() {
    val m = remember { PlTank() }
    var run by remember { mutableStateOf(true) }
    var use by remember { mutableStateOf(1.2f) }
    var noise by remember { mutableStateOf(2f) }
    var low by remember { mutableStateOf(25f) }
    var mode by remember { mutableStateOf(0) }
    val f = plFrames(run) { dt ->
        val d = dt * 2f
        m.tt += d
        m.meas = (m.level + noise * sin(m.tt * 7.1f) * cos(m.tt * 3.3f)).coerceIn(0f, 100f)
        val was = m.pump
        if (mode == 1) m.pump = false else {
            if (m.meas <= low) m.pump = true
            if (m.meas >= 85f) m.pump = false
        }
        if (m.pump != was) m.cycles++
        m.level = (m.level + d * ((if (m.pump) 3.5f else 0f) - use)).coerceIn(0f, 100f)
        m.tr.tick(dt, 0.1f, m.level, m.meas)
    }
    HintText("Try: shrink the gap between start and stop levels (start at 70) and raise the sensor noise to see the pump chatter.")
    PlCanvas(620f / 230f, f) { s, t ->
        val water = m.level / 100f * 150f
        drawRoundRect(Color(0xFF93C5FD), Offset(22f * s, (190f - water) * s), Size(106f * s, water * s), CornerRadius(3f * s))
        drawRoundRect(PartInk, Offset(20f * s, 40f * s), Size(110f * s, 150f * s), CornerRadius(6f * s), style = Stroke(3f * s))
        plBlk(s, 30f, 8f, 90f, 26f, "HC-SR04", Color(0xFFFEF3C7))
        if (mode == 0) dashed(s, ToolTeal, 75f, 36f, 75f, 190f - water) else lbl("NO ECHO", 75f * s, 120f * s, 12f * s, Red)
        plBlk(s, 255f, 30f, 110f, 150f, "ARDUINO")
        wire(s, PartInk, 120f, 17f, 185f, 17f, 185f, 60f, 255f, 60f)
        wire(s, PartInk, 120f, 29f, 205f, 29f, 205f, 80f, 255f, 80f)
        lbl("TRIG D9", 300f * s, 64f * s, 9f * s, PartInk)
        lbl("ECHO D10", 302f * s, 84f * s, 9f * s, PartInk)
        lbl("D6", 340f * s, 100f * s, 9f * s, PartInk)
        plLowSide(s, t, m.pump, "PUMP")
    }
    PlCanvas(620f / 120f, f) { s, _ ->
        plPlot(s, 6f, 108f, m.tr, 0f, 100f, "true level (teal) · measured (grey) %", ToolTeal, Grey)
        l(s, Live, 20f, 114f - low * 1.08f, 600f, 114f - low * 1.08f, 1.5f)
    }
    PlControls(run, { run = !run }) { m.reset(); run = true }
    SchChips(listOf("Normal", "Echo lost"), mode) { mode = it }
    SchSlider("Water use", "${plf(use)} %/s", use, 0.2f..4f, 0.1f) { use = it }
    SchSlider("Sensor noise", "±${plf(noise)} %", noise, 0f..8f, 0.5f) { noise = it }
    SchSlider("Start pump below", "${plf(low, 0)} %", low, 10f..70f, 5f) { low = it }
    SchTiles("Level" to "${plf(m.meas, 0)} %", "Pump" to (if (m.pump) "ON" else "OFF"), "Pump starts" to "${m.cycles}")
    if (mode == 1) PlVerdict(!m.pump, "Fail-safe: the pump is forced off when the echo is lost.", "Pump still running without a valid reading.")
    else PlVerdict(m.cycles <= 2 + (m.tt / 30f).toInt(), "Pump switches rarely, with no chatter.", "Pump is chattering. Widen the band or filter the reading.")
}

// =============================================================== 3. line-following rover

private fun plLine(x: Float) = 40f * sin(x / 55f)
private fun plRefl(x: Float, y: Float): Float { val d = y - plLine(x); return exp(-d * d / 81f) }

private class PlRover {
    var x = 0f; var y = 0f; var psi = 0f
    var rl = 0f; var rr = 0f
    var state = 0
    var maxErr = 0f
    var hold = 0f
    val trail = FloatArray(600)
    var n = 0
    private var acc = 0f
    fun reset() { x = 0f; y = 0f; psi = 0f; state = 0; maxErr = 0f; hold = 0f; n = 0 }
    fun step(dt: Float, kp: Float, v: Float, stopCm: Float, obstacle: Boolean, lifted: Boolean) {
        val sx = x + 14f * cos(psi)
        val sy = y + 14f * sin(psi)
        rl = if (lifted) 0f else plRefl(sx, sy + 8f * cos(psi))
        rr = if (lifted) 0f else plRefl(sx, sy - 8f * cos(psi))
        if (state == 3) { hold += dt; if (hold > 2f) reset(); return }
        val gap = if (obstacle) 380f - x - 14f else 999f
        state = when {
            x >= 580f -> 3
            gap < stopCm -> 1
            rl < 0.05f && rr < 0.05f -> 2
            else -> 0
        }
        if (state != 0) return
        psi += 4f * kp * (rl - rr) * dt
        x += v * cos(psi) * dt
        y += v * sin(psi) * dt
        maxErr = max(maxErr, abs(y - plLine(x)))
        acc += dt
        if (acc > 0.05f && n < 300) { acc = 0f; trail[2 * n] = x; trail[2 * n + 1] = y; n++ }
    }
}

@Composable
private fun PlRoverSim() {
    val m = remember { PlRover() }
    var run by remember { mutableStateOf(true) }
    var kp by remember { mutableStateOf(2f) }
    var speed by remember { mutableStateOf(70f) }
    var stopCm by remember { mutableStateOf(40f) }
    var mode by remember { mutableStateOf(0) }
    val f = plFrames(run) { dt -> m.step(dt, kp, speed, stopCm, mode == 1, mode == 2) }
    HintText("Try: drop the steering gain to 0.3 or raise the speed to 140 and watch the rover lose the line and stop safely.")
    PlCanvas(620f / 230f, f) { s, t ->
        plBlk(s, 230f, 25f, 120f, 170f, "ARDUINO")
        plBlk(s, 20f, 20f, 100f, 36f, "IR LEFT", Color(0xFFFEF3C7))
        plBlk(s, 20f, 70f, 100f, 36f, "IR RIGHT", Color(0xFFFEF3C7))
        plBlk(s, 20f, 120f, 100f, 36f, "HC-SR04", Color(0xFFFEF3C7))
        wire(s, PartInk, 120f, 38f, 175f, 38f, 175f, 60f, 230f, 60f)
        wire(s, PartInk, 120f, 88f, 190f, 88f, 190f, 85f, 230f, 85f)
        wire(s, PartInk, 120f, 138f, 205f, 138f, 205f, 125f, 230f, 125f)
        lbl("A0", 246f * s, 64f * s, 9f * s, PartInk); lbl("A1", 246f * s, 89f * s, 9f * s, PartInk); lbl("D2/D3", 252f * s, 129f * s, 9f * s, PartInk)
        plBlk(s, 410f, 40f, 110f, 100f, "TB6612", Color(0xFFDBEAFE))
        wire(s, PartInk, 350f, 70f, 410f, 70f); wire(s, PartInk, 350f, 100f, 410f, 100f)
        lbl("PWM", 380f * s, 64f * s, 9f * s, PartInk); lbl("DIR", 380f * s, 94f * s, 9f * s, PartInk)
        wire(s, PartInk, 520f, 65f, 553f, 65f); symMotor(s, 570f, 65f)
        wire(s, PartInk, 520f, 115f, 553f, 115f); symMotor(s, 570f, 115f)
        symBattery(s, 450f, 190f)
        wire(s, PartInk, 450f, 163f, 450f, 140f)
        lbl("VM battery", 520f * s, 196f * s, 9f * s, PartInk)
        if (m.state == 0) { flow(s, t * 0.7f, Live, 520f, 65f, 553f, 65f); flow(s, t * 0.7f, Live, 520f, 115f, 553f, 115f) }
    }
    PlCanvas(620f / 170f, f) { s, _ ->
        drawRoundRect(Color(0xFFF1F7F5), Offset(0f, 0f), Size(620f * s, 170f * s), CornerRadius(8f * s))
        val p = Path()
        for (i in 0..116) {
            val px = (20f + i * 5f) * s
            val py = (85f - plLine(i * 5f)) * s
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        drawPath(p, Color(0xFF475569), style = Stroke(14f * s))
        l(s, Red, 600f, 20f, 600f, 150f, 4f)
        if (mode == 1) drawRoundRect(Red, Offset((20f + 380f - 9f) * s, (85f - plLine(380f) - 14f) * s), Size(18f * s, 28f * s), CornerRadius(3f * s))
        for (i in 1 until m.n) l(s, ToolTeal, 20f + m.trail[2 * i - 2], 85f - m.trail[2 * i - 1], 20f + m.trail[2 * i], 85f - m.trail[2 * i + 1], 2.5f)
        val cx = (20f + m.x) * s
        val cy = (85f - m.y) * s
        rotate(-m.psi * 180f / PI.toFloat(), Offset(cx, cy)) {
            drawRoundRect(Live, Offset(cx - 14f * s, cy - 8f * s), Size(28f * s, 16f * s), CornerRadius(4f * s))
            drawCircle(PlGreen.copy(alpha = 0.2f + 0.8f * m.rl), 4f * s, Offset(cx + 14f * s, cy - 8f * s))
            drawCircle(PlGreen.copy(alpha = 0.2f + 0.8f * m.rr), 4f * s, Offset(cx + 14f * s, cy + 8f * s))
        }
    }
    PlControls(run, { run = !run }) { m.reset(); run = true }
    SchChips(listOf("Normal", "Obstacle ahead", "Sensor lifted"), mode) { mode = it }
    SchSlider("Steering gain", plf(kp), kp, 0.3f..6f, 0.1f) { kp = it }
    SchSlider("Speed", "${plf(speed, 0)} cm/s", speed, 40f..140f, 10f) { speed = it }
    SchSlider("Stop distance", "${plf(stopCm, 0)} cm", stopCm, 10f..120f, 10f) { stopCm = it }
    SchTiles("State" to listOf("FOLLOWING", "STOP · OBSTACLE", "STOP · LINE LOST", "FINISHED")[m.state], "Sensors L · R" to "${plf(m.rl, 2)} · ${plf(m.rr, 2)}", "Max line error" to "${plf(m.maxErr)} cm")
    when (m.state) {
        3 -> PlVerdict(true, "Track completed, max line error ${plf(m.maxErr)} cm.", "")
        1 -> PlVerdict(true, "Stopped before the obstacle. Remove it and the rover resumes.", "")
        2 -> PlVerdict(false, "", "Line lost, so the rover stopped instead of driving blind. Raise the gain or lower the speed, then Reset.")
        else -> HintText("Running. Test curves, obstacles and line loss, then record the result.")
    }
}

// =============================================================== 4. closed-loop DC motor

private class PlMotor {
    var w = 0f; var integ = 0f; var pwm = 0f; var err = 0f; var ctl = 0f; var ang = 0f
    val tr = PlTrace()
    fun reset() { w = 0f; integ = 0f; pwm = 0f; err = 0f; ctl = 0f; tr.fill(0f, 0f) }
}

@Composable
private fun PlMotorSim() {
    val m = remember { PlMotor() }
    var run by remember { mutableStateOf(true) }
    var sp by remember { mutableStateOf(1500f) }
    var load by remember { mutableStateOf(0f) }
    var kp by remember { mutableStateOf(0.05f) }
    var ki by remember { mutableStateOf(0.15f) }
    var tsMs by remember { mutableStateOf(20f) }
    var mode by remember { mutableStateOf(1) }
    val f = plFrames(run) { dt ->
        val ts = tsMs / 1000f
        var left = dt
        while (left > 0f) {
            val h = min(0.004f, left)
            left -= h
            m.ctl += h
            if (m.ctl >= ts) {
                m.ctl -= ts
                val q = 60f / (360f * ts)
                val wm = (m.w / q).roundToInt() * q
                m.err = sp - wm
                val sat = (m.pwm >= 255f && m.err > 0f) || (m.pwm <= 0f && m.err < 0f)
                if (mode == 1 && !sat) m.integ = (m.integ + m.err * ts).coerceIn(-300f, 300f)
                m.pwm = (sp / 3300f * 255f + kp * m.err + (if (mode == 1) ki * m.integ else 0f)).coerceIn(0f, 255f)
            }
            m.w += h * (max(0f, 3300f * m.pwm / 255f - 900f * load) - m.w) / 0.35f
        }
        m.ang += m.w / 500f * dt
        m.tr.tick(dt, 0.05f, m.w, sp)
    }
    HintText("Try: add load with P only (steady error stays), switch to PI (error removed), then slow the sampling to 200 ms.")
    PlCanvas(620f / 230f, f) { s, t ->
        plBlk(s, 20f, 30f, 110f, 160f, "ARDUINO")
        plBlk(s, 250f, 40f, 110f, 100f, "H-BRIDGE", Color(0xFFDBEAFE))
        wire(s, PartInk, 130f, 70f, 250f, 70f); wire(s, PartInk, 130f, 100f, 250f, 100f)
        lbl("D5 PWM", 190f * s, 64f * s, 9f * s, PartInk); lbl("D7/D8 DIR", 190f * s, 94f * s, 9f * s, PartInk)
        wire(s, PartInk, 360f, 70f, 440f, 70f, 440f, 74f); wire(s, PartInk, 360f, 110f, 440f, 110f, 440f, 106f)
        symMotor(s, 440f, 90f)
        l(s, PartInk, 456f, 90f, 476f, 90f, 3f)
        drawCircle(Color.White, 26f * s, Offset(500f * s, 90f * s))
        drawCircle(PartInk, 26f * s, Offset(500f * s, 90f * s), style = Stroke(2.5f * s))
        for (i in 0 until 8) {
            val a = m.ang + i * (PI.toFloat() / 4f)
            if (i % 2 == 0) l(s, PartInk, 500f, 90f, 500f + 24f * cos(a), 90f + 24f * sin(a), 4f)
        }
        lbl("ENCODER", 500f * s, 132f * s, 9f * s, PartInk)
        wire(s, PartInk, 500f, 116f, 500f, 172f, 130f, 172f)
        lbl("A → D2 (interrupt)", 300f * s, 188f * s, 9f * s, PartInk)
        symBattery(s, 305f, 195f)
        wire(s, PartInk, 305f, 168f, 305f, 140f)
        lbl("VM supply", 360f * s, 160f * s, 9f * s, PartInk)
        if (m.pwm > 5f) { flow(s, t * 0.8f, Live, 360f, 70f, 440f, 70f, 440f, 74f); flow(s, t * 0.8f, Live, 440f, 106f, 440f, 110f, 360f, 110f) }
    }
    PlCanvas(620f / 120f, f) { s, _ -> plPlot(s, 6f, 108f, m.tr, 0f, 3200f, "speed RPM (teal) · target (grey)", ToolTeal, Grey) }
    PlControls(run, { run = !run }) { m.reset(); run = true }
    SchChips(listOf("P only", "PI"), mode) { mode = it }
    SchSlider("Target speed", "${plf(sp, 0)} RPM", sp, 0f..3000f, 100f) { sp = it }
    SchSlider("Load on shaft", "${plf(load * 100f, 0)} %", load, 0f..1f, 0.05f) { load = it }
    SchSlider("Kp (proportional)", plf(kp, 2), kp, 0f..0.3f, 0.01f) { kp = it }
    if (mode == 1) SchSlider("Ki (integral)", plf(ki, 2), ki, 0f..1f, 0.05f) { ki = it }
    SchSlider("Sample interval", "${plf(tsMs, 0)} ms", tsMs, 10f..200f, 10f) { tsMs = it }
    SchTiles("Speed" to "${m.w.roundToInt()} RPM", "PWM" to "${(m.pwm / 2.55f).roundToInt()} %", "Error" to "${m.err.roundToInt()} RPM")
    PlVerdict(sp > 0f && abs(sp - m.w) <= 0.03f * sp, "Within 3 % of the target.", "More than 3 % from the target. Check load, gains and sample interval.")
}

// =============================================================== 5. local IoT dashboard

private class PlIot {
    var tt = 0f; var lastRx = 0f; var lastVal = 28f; var nextSend = 1f
    val pk = ArrayList<FloatArray>()
    val rng = Random(7)
    val tr = PlTrace()
    fun reset() { tt = 0f; lastRx = 0f; lastVal = 28f; nextSend = 1f; pk.clear(); tr.fill(0f, 0f) }
}

@Composable
private fun PlIotSim() {
    val m = remember { PlIot() }
    var run by remember { mutableStateOf(true) }
    var interval by remember { mutableStateOf(2f) }
    var quality by remember { mutableStateOf(80f) }
    var mode by remember { mutableStateOf(0) }
    val f = plFrames(run) { dt ->
        m.tt += dt
        if (m.tt >= m.nextSend) {
            m.nextSend = m.tt + interval
            val lost = mode == 1 || m.rng.nextFloat() * 100f > quality
            m.pk.add(floatArrayOf(0f, if (lost) 1f else 0f, 28f + 3f * sin(m.tt * 0.2f)))
        }
        val iter = m.pk.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p[0] += dt / 0.6f
            if (p[0] >= 1f) { if (p[1] == 0f) { m.lastRx = m.tt; m.lastVal = p[2] }; iter.remove() }
        }
        m.tr.tick(dt, 0.1f, min(m.tt - m.lastRx, 30f), min(2.5f * interval, 30f))
    }
    val age = m.tt - m.lastRx
    val status = if (age > 6f * interval) 2 else if (age > 2.5f * interval) 1 else 0
    HintText("Try: lower the Wi-Fi quality, then switch to Wi-Fi down. Watch the data age climb and the dashboard warn.")
    PlCanvas(620f / 230f, f) { s, t ->
        plBlk(s, 20f, 60f, 100f, 60f, "DHT22", Color(0xFFFEF3C7))
        lbl("3V3", 150f * s, 14f * s, 9f * s, PartInk)
        wire(s, PartInk, 150f, 18f, 150f, 22f)
        rotate(90f, Offset(150f * s, 38f * s)) { symResistor(s, 150f, 38f, 16f) }
        wire(s, PartInk, 150f, 54f, 150f, 90f, 190f, 90f)
        wire(s, PartInk, 120f, 90f, 150f, 90f)
        drawCircle(PartInk, 4f * s, Offset(150f * s, 90f * s))
        lbl("4.7 kΩ", 180f * s, 42f * s, 9f * s, PartInk)
        lbl("DATA → GPIO4", 120f * s, 112f * s, 9f * s, ToolMuted)
        lbl("GND", 70f * s, 140f * s, 9f * s, ToolMuted)
        plBlk(s, 190f, 30f, 130f, 150f, "ESP32")
        plBlk(s, 410f, 40f, 90f, 60f, "ROUTER", Color(0xFFDBEAFE))
        dashed(s, ToolTeal, 320f, 70f, 410f, 70f)
        lbl("Wi-Fi", 365f * s, 60f * s, 10f * s, PartInk)
        wire(s, PartInk, 455f, 100f, 455f, 160f, 520f, 160f)
        plBlk(s, 520f, 135f, 90f, 50f, "BROWSER", if (age < 0.5f) Color(0xFFFDE68A) else Color(0xFFE5E7EB))
        for (p in m.pk) {
            val x = 320f + 90f * p[0]
            if (p[1] == 0f) drawCircle(Live, 5f * s, Offset(x * s, 70f * s))
            else if (p[0] < 0.55f) drawCircle(Red, 5f * s, Offset(x * s, 70f * s))
        }
        if (status > 0) lbl("DATA STALE", 565f * s, 210f * s, 12f * s, Red)
    }
    PlCanvas(620f / 120f, f) { s, _ ->
        plPlot(s, 6f, 108f, m.tr, 0f, 30f, "data age s (teal) · stale limit (grey)", ToolTeal, Grey)
    }
    PlControls(run, { run = !run }) { m.reset(); run = true }
    SchChips(listOf("Normal", "Wi-Fi down"), mode) { mode = it }
    SchSlider("Send interval", "${plf(interval, 0)} s", interval, 1f..10f, 1f) { interval = it }
    SchSlider("Wi-Fi quality", "${plf(quality, 0)} %", quality, 0f..100f, 10f) { quality = it }
    SchTiles("Last reading" to "${plf(m.lastVal)} °C", "Data age" to "${plf(age)} s", "Dashboard" to listOf("LIVE", "STALE", "OFFLINE")[status])
    PlVerdict(status == 0, "Fresh data is shown as live.", "The dashboard must flag old data. Never present a stale value as current.")
}

// =============================================================== 6. low-voltage test station

@Composable
private fun PlBenchSim() {
    var vs by remember { mutableStateOf(9f) }
    var rs by remember { mutableStateOf(1f) }
    var tol5 by remember { mutableStateOf(0) }
    var zener by remember { mutableStateOf(1) }
    val r1 = 22000f
    val r2 = 10000f
    val ratio = r2 / (r1 + r2)
    val fullScale = 5f / ratio
    val tol = if (tol5 == 1) 0.05f else 0.01f
    fun pinOf(v: Float, rsK: Float): Float {
        val vin = v * (r1 + r2) / (r1 + r2 + rsK * 1000f)
        val raw = vin * ratio
        return if (zener == 1) min(raw, 5.1f) else raw
    }
    fun readingOf(v: Float, rsK: Float): Float = (min(pinOf(v, rsK), 5f) / 5f * 1023f).roundToInt() * 5f / 1023f / ratio
    val pin = pinOf(vs, rs)
    val code = (min(pin, 5f) / 5f * 1023f).roundToInt()
    val reading = readingOf(vs, rs)
    val lo = reading * ratio / (r2 * (1f + tol) / (r1 * (1f - tol) + r2 * (1f + tol)))
    val hi = reading * ratio / (r2 * (1f - tol) / (r1 * (1f + tol) + r2 * (1f - tol)))
    val unc = (hi - lo) / 2f + 5f / 1023f / ratio / 2f
    val danger = pin > 5.3f
    val over = vs > fullScale
    HintText("Try: push the source above full scale with the zener off, add source resistance, and compare the 1 % and 5 % resistors.")
    PlCanvas(620f / 230f, 0) { s, t ->
        symSource(s, 45f, 120f, "Vs")
        wire(s, PartInk, 45f, 102f, 45f, 50f, 70f, 50f)
        symResistor(s, 100f, 50f, 30f)
        wire(s, PartInk, 130f, 50f, 200f, 50f, 200f, 63f)
        rotate(90f, Offset(200f * s, 85f * s)) { symResistor(s, 200f, 85f, 22f) }
        wire(s, PartInk, 200f, 107f, 200f, 128f)
        rotate(90f, Offset(200f * s, 150f * s)) { symResistor(s, 200f, 150f, 22f) }
        wire(s, PartInk, 200f, 172f, 200f, 190f)
        wire(s, PartInk, 45f, 138f, 45f, 190f, 200f, 190f)
        symGround(s, 120f, 190f)
        drawCircle(PartInk, 4f * s, Offset(200f * s, 120f * s))
        wire(s, PartInk, 200f, 120f, 330f, 120f)
        if (zener == 1) {
            wire(s, PartInk, 250f, 120f, 250f, 128f); wire(s, PartInk, 250f, 172f, 250f, 190f, 200f, 190f)
            rotate(-90f, Offset(250f * s, 150f * s)) { symDiode(s, 250f, 150f, 22f) }
            lbl("D1 5.1 V zener", 300f * s, 155f * s, 9f * s, PartInk)
        }
        plBlk(s, 330f, 70f, 110f, 100f, "A0 · ADC")
        lbl("Rs", 100f * s, 36f * s, 9f * s, PartInk); lbl("R1 22k", 232f * s, 88f * s, 9f * s, PartInk); lbl("R2 10k", 232f * s, 152f * s, 9f * s, PartInk)
        lbl("${plf(pin, 2)} V", 285f * s, 112f * s, 10f * s, if (danger) Red else ToolTeal)
        lbl("${plf(reading, 2)} V", 540f * s, 115f * s, 24f * s, if (danger || over) Red else ToolTeal)
        lbl("± ${plf(unc, 2)} V", 540f * s, 140f * s, 11f * s, ToolMuted)
        if (!danger) flow(s, t * 0.5f, Live, 45f, 102f, 45f, 50f, 130f, 50f, 200f, 50f, 200f, 120f, 330f, 120f)
    }
    PlCanvas(620f / 150f, 0) { s, _ ->
        plotBox(s, 20f, 10f, 580f, 130f)
        dashed(s, Grey, 20f, 140f, 600f, 10f)
        plotCurve(s, 20f, 10f, 580f, 130f, ToolTeal) { u -> readingOf(u * 20f, rs) / 20f }
        drawCircle(Live, 6f * s, Offset((20f + vs / 20f * 580f) * s, (140f - reading / 20f * 130f) * s))
        lbl("reading vs source voltage, 0 to 20 V (dashed = ideal)", 596f * s, 24f * s, 9f * s, ToolMuted, Paint.Align.RIGHT)
    }
    SchChips(listOf("Resistors 1 %", "Resistors 5 %"), tol5) { tol5 = it }
    SchChips(listOf("Zener off", "Zener on"), zener) { zener = it }
    SchSlider("Source voltage", "${plf(vs)} V", vs, 0f..20f, 0.5f) { vs = it }
    SchSlider("Source resistance", "${plf(rs)} kΩ", rs, 0f..10f, 0.5f) { rs = it }
    SchTiles("ADC pin" to "${plf(pin, 2)} V", "ADC code" to "$code / 1023", "Full scale" to "${plf(fullScale)} V")
    if (danger) PlVerdict(false, "", "ADC pin above 5 V can damage the input. Add a clamp or reduce the range.")
    else if (over) PlVerdict(false, "", "Input exceeds the ${plf(fullScale)} V range. The reading saturates and is wrong.")
    else PlVerdict(abs(reading - vs) <= unc + 0.1f, "Reading agrees with the source within the stated uncertainty.", "Error is larger than the uncertainty. A high source resistance loads the divider.")
}
