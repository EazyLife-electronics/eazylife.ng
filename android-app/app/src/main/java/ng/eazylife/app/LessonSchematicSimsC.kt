package ng.eazylife.app

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.PriorityQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/* Lessons 18–23: real-time scheduling, motor control, differential drive, sensor fusion and planning, IoT radio, logic gates. */

private val TaskColors = listOf(ToolTeal, Live, Blue)
private fun fx(x: Float, d: Int = 1) = String.format(java.util.Locale.US, "%.${d}f", x)
private fun fxd(x: Double, d: Int = 1) = String.format(java.util.Locale.US, "%.${d}f", x)
private fun hash(i: Int): Double { val x = sin(i * 12.9898) * 43758.5453; return (x - floor(x)) * 2.0 - 1.0 }
private fun heading(text: String) = text

// =============================================================== Module 18: real-time scheduling

private class Slice(val task: Int, val start: Double, val end: Double)
private class JobRec(val task: Int, val release: Double, val deadline: Double, var finish: Double)
private class SchedRun(val slices: List<Slice>, val jobs: List<JobRec>, val misses: IntArray, val worst: DoubleArray)

private fun runScheduler(periods: DoubleArray, execs: DoubleArray, preemptive: Boolean, horizon: Double): SchedRun {
    val dt = 0.1
    val steps = (horizon / dt).toInt()
    val jobs = ArrayList<JobRec>()
    val remaining = ArrayList<Double>()
    for (task in periods.indices) {
        var r = 0.0
        while (r < horizon - 1e-9) { jobs.add(JobRec(task, r, r + periods[task], -1.0)); remaining.add(execs[task]); r += periods[task] }
    }
    val slices = ArrayList<Slice>()
    var running = -1
    for (step in 0 until steps) {
        val t = step * dt
        var best = -1
        for (j in jobs.indices) {
            if (jobs[j].release <= t + 1e-9 && remaining[j] > 1e-9) {
                if (best < 0 || jobs[j].task < jobs[best].task || (jobs[j].task == jobs[best].task && jobs[j].release < jobs[best].release)) best = j
            }
        }
        if (preemptive || running < 0 || remaining[running] <= 1e-9) running = best
        if (running >= 0) {
            remaining[running] -= dt
            val last = slices.lastOrNull()
            if (last != null && last.task == jobs[running].task && abs(last.end - t) < 1e-6) slices[slices.size - 1] = Slice(last.task, last.start, t + dt)
            else slices.add(Slice(jobs[running].task, t, t + dt))
            if (remaining[running] <= 1e-9) jobs[running].finish = t + dt
        }
    }
    val misses = IntArray(periods.size)
    val worst = DoubleArray(periods.size)
    for (j in jobs) {
        val late = if (j.finish < 0) j.deadline <= horizon else j.finish > j.deadline + 1e-6
        if (late) misses[j.task]++
        if (j.finish >= 0) worst[j.task] = max(worst[j.task], j.finish - j.release)
    }
    return SchedRun(slices, jobs, misses, worst)
}

@Composable
internal fun SchedulerSim() {
    var preemptive by remember { mutableStateOf(0) }
    var ctrlMs by remember { mutableStateOf(5f) }
    var dispMs by remember { mutableStateOf(30f) }
    val periods = doubleArrayOf(10.0, 20.0, 100.0)
    val execs = doubleArrayOf(2.0, ctrlMs.toDouble(), dispMs.toDouble())
    val run = remember(preemptive, ctrlMs, dispMs) { runScheduler(periods, execs, preemptive == 1, 200.0) }
    val util = (0..2).sumOf { execs[it] / periods[it] }
    val totalMiss = run.misses.sum()
    val names = listOf("Sensor read (10 ms)", "Control loop (20 ms)", "Display update (100 ms)")

    SchChips(listOf("Super-loop: tasks run to completion", "RTOS: higher priority preempts"), preemptive) { preemptive = it }

    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 250f)) {
        val s = size.width / 620f
        val x0 = 70f; val w = 530f; val perMs = w / 200f
        plotBox(s, x0, 10f, w, 190f)
        for (m in 0..200 step 20) {
            l(s, Color(0xFFDCE8E4), x0 + m * perMs, 10f, x0 + m * perMs, 200f, 1f)
            lbl("$m", (x0 + m * perMs) * s, 214f * s, 9f * s)
        }
        for (t in 0..2) {
            val top = 18f + t * 60f
            lbl(listOf("Sensor", "Control", "Display")[t], 36f * s, (top + 28f) * s, 10f * s, TaskColors[t])
            l(s, Grey, x0, top + 44f, x0 + w, top + 44f, 1f)
        }
        run.slices.forEach { sl ->
            val top = 18f + sl.task * 60f
            drawRoundRect(
                TaskColors[sl.task],
                Offset(((x0 + sl.start * perMs) * s).toFloat(), ((top + 10f) * s)),
                Size((((sl.end - sl.start) * perMs) * s).toFloat(), 32f * s),
                CornerRadius(3f * s)
            )
        }
        run.jobs.forEach { j ->
            val top = 18f + j.task * 60f
            val late = if (j.finish < 0) j.deadline <= 200.0 else j.finish > j.deadline + 1e-6
            val releaseX = (x0 + j.release * perMs).toFloat()
            val deadlineX = (x0 + j.deadline * perMs).toFloat()
            l(s, Grey, releaseX, top + 4f, releaseX, top + 44f, 1.5f)
            if (j.deadline <= 200.0) l(s, if (late) Red else Color(0xFF9CA3AF), deadlineX, top + 4f, deadlineX, top + 44f, if (late) 3.5f else 1.2f)
            if (late && j.deadline <= 200.0) lbl("MISS", deadlineX * s, (top + 2f) * s, 8f * s, Red)
        }
        lbl("milliseconds", 335f * s, 236f * s, 10f * s, ToolMuted)
        lbl("grey line = job released · red line = deadline missed", 335f * s, 247f * s, 9f * s, ToolMuted)
    }

    SchTiles("CPU utilisation" to "${fxd(util * 100, 0)} %", "Missed deadlines" to "$totalMiss", "Sensor worst response" to sig(run.worst[0], 3) + " ms")
    Text(
        if (totalMiss == 0) "All deadlines met." else "Deadlines missed — sensor ${run.misses[0]}, control ${run.misses[1]}, display ${run.misses[2]}.",
        color = if (totalMiss == 0) Brand.teal else Red, fontWeight = FontWeight.Bold, fontSize = 13.sp
    )
    SchSlider("Control task run time", "${sig(ctrlMs.toDouble())} ms", ctrlMs, 1f..15f, 1f) { ctrlMs = it }
    SchSlider("Display task run time", "${sig(dispMs.toDouble())} ms", dispMs, 5f..60f, 5f) { dispMs = it }
    HintText(
        if (preemptive == 0) "In a super-loop each task runs until it finishes. A long display update blocks the 10 ms sensor task, so its deadline is missed even though the CPU is far from full. Fix it by splitting the long task into short steps, or by using timer interrupts."
        else "With preemption the scheduler pauses the low-priority display job whenever a faster task is released, so the short tasks meet their deadlines as long as total utilisation is sensible. Priorities follow rate-monotonic order: shortest period first."
    )
    HintText("Task set: sensor 2 ms every 10 ms, control every 20 ms, display every 100 ms. Utilisation = Σ (run time ÷ period). Context-switch time is ignored in this model.")
}

// =============================================================== Module 19: H-bridge and closed-loop speed control

private class MotorRun(val speed: FloatArray, val duty: FloatArray, val before: Double, val dip: Double, val after: Double, val overshoot: Double)

private fun runMotor(ctrl: Int, kp: Double, ki: Double): MotorRun {
    val dt = 0.005
    val n = 1200
    val sp = 1500.0
    val delay = 8
    var w = 0.0
    var integ = 0.0
    val sp1 = FloatArray(n)
    val du = FloatArray(n)
    var peak = 0.0
    var dipMin = 1e9
    for (k in 0 until n) {
        val t = k * dt
        val meas = if (k >= delay) sp1[k - delay].toDouble() else 0.0
        val e = sp - meas
        var u = when (ctrl) {
            0 -> sp / 3000.0
            1 -> kp * e / 1500.0
            else -> {
                val next = integ + ki * e / 1500.0 * dt
                val trial = kp * e / 1500.0 + next
                if (trial in 0.0..1.0) integ = next
                kp * e / 1500.0 + integ
            }
        }
        u = u.coerceIn(0.0, 1.0)
        val d = if (t >= 3.0) 600.0 else 0.0
        w += dt / 0.3 * (3000.0 * u - w - d)
        sp1[k] = w.toFloat(); du[k] = u.toFloat()
        if (t < 3.0) peak = max(peak, w)
        if (t >= 3.0) dipMin = min(dipMin, w)
    }
    return MotorRun(sp1, du, sp1[(2.95 / dt).toInt()].toDouble(), dipMin, sp1[n - 1].toDouble(), max(0.0, (peak - sp) / sp * 100))
}

@Composable
internal fun MotorControlSim() {
    var bridge by remember { mutableStateOf(0) }
    var pwm by remember { mutableStateOf(70f) }
    var ctrl by remember { mutableStateOf(2) }
    var kp by remember { mutableStateOf(3f) }
    var ki by remember { mutableStateOf(6f) }
    val run = remember(ctrl, kp, ki) { runMotor(ctrl, kp.toDouble(), ki.toDouble()) }
    val states = listOf("Q1 + Q4 ON: motor turns forward", "Q3 + Q2 ON: motor turns in reverse", "Q2 + Q4 ON: motor terminals shorted, strong braking", "All OFF: motor freewheels (coasts)")

    SchChips(listOf("Forward", "Reverse", "Brake", "Coast"), bridge) { bridge = it }
    SchCanvas(620f / 235f) { s, clock ->
        val pulse = (clock * 6f) % 1f < pwm / 100f
        val on = when (bridge) { 0 -> listOf(true, false, false, pulse); 1 -> listOf(false, pulse, true, false); 2 -> listOf(false, true, false, true); else -> listOf(false, false, false, false) }
        // Q1 top-left, Q2 bottom-left, Q3 top-right, Q4 bottom-right
        val live = Live
        wire(s, PartInk, 240f, 22f, 400f, 22f)
        wire(s, PartInk, 240f, 22f, 240f, 48f); wire(s, PartInk, 240f, 88f, 240f, 152f); wire(s, PartInk, 240f, 192f, 240f, 212f)
        wire(s, PartInk, 400f, 22f, 400f, 48f); wire(s, PartInk, 400f, 88f, 400f, 152f); wire(s, PartInk, 400f, 192f, 400f, 212f)
        wire(s, PartInk, 240f, 212f, 400f, 212f)
        wire(s, PartInk, 240f, 120f, 304f, 120f); wire(s, PartInk, 336f, 120f, 400f, 120f)
        lbl("Vm (motor supply)", 320f * s, 14f * s, 10f * s, ToolInk)
        symGround(s, 320f, 212f)
        val centres = listOf(240f to 68f, 240f to 172f, 400f to 68f, 400f to 172f)
        val names = listOf("Q1", "Q2", "Q3", "Q4")
        for (i in 0..3) {
            val (cx, cy) = centres[i]
            drawRoundRect(if (on[i]) Color(0xFFD7F5E6) else Color.White, Offset((cx - 22f) * s, (cy - 20f) * s), Size(44f * s, 40f * s), CornerRadius(6f * s))
            drawRoundRect(if (on[i]) ToolTeal else PartInk, Offset((cx - 22f) * s, (cy - 20f) * s), Size(44f * s, 40f * s), CornerRadius(6f * s), style = Stroke(2.5f * s))
            lbl(names[i], cx * s, (cy - 2f) * s, 13f * s, ToolInk); lbl(if (on[i]) "ON" else "off", cx * s, (cy + 14f) * s, 10f * s, if (on[i]) ToolTeal else ToolMuted)
        }
        symMotor(s, 320f, 120f)
        val ph = (clock * 0.9f) % 1f
        when (bridge) {
            0 -> if (pulse) flow(s, ph, live, 240f, 22f, 240f, 120f, 304f, 120f, 336f, 120f, 400f, 120f, 400f, 212f)
            1 -> if (pulse) flow(s, ph, live, 400f, 22f, 400f, 120f, 336f, 120f, 304f, 120f, 240f, 120f, 240f, 212f)
            2 -> flow(s, ph, Blue, 240f, 120f, 240f, 212f, 400f, 212f, 400f, 120f, 336f, 120f)
        }
    }
    SchSlider("PWM duty (low-side switch)", "${pwm.roundToInt()} %", pwm, 10f..100f, 5f) { pwm = it }
    HintText(states[bridge] + ". Never turn on Q1 and Q2 (or Q3 and Q4) together: that is a shoot-through short circuit across the supply.")

    // closed-loop speed control
    SchChips(listOf("Open loop", "P control", "PI control"), ctrl) { ctrl = it }
    SchCanvas(620f / 250f) { s, clock ->
        plotBox(s, 56f, 10f, 540f, 140f)
        plotBox(s, 56f, 164f, 540f, 56f)
        fun yS(v: Double) = (10.0 + 140.0 * (1.0 - v / 2000.0)).toFloat()
        dashed(s, ToolInk, 56f, yS(1500.0), 596f, yS(1500.0)); lbl("target 1500 RPM", 520f * s, (yS(1500.0) - 5f) * s, 10f * s, ToolInk)
        l(s, Live.copy(alpha = 0.6f), 56f + 540f * 0.5f, 10f, 56f + 540f * 0.5f, 220f, 1.5f); lbl("load added at 3 s", (56f + 540f * 0.5f) * s, 232f * s, 10f * s, Live)
        val sp = Path(); val up = Path()
        for (i in run.speed.indices) {
            val x = (56f + 540f * i / (run.speed.size - 1)) * s
            val ys = yS(run.speed[i].toDouble()) * s
            val yu = (164f + 56f * (1f - run.duty[i])) * s
            if (i == 0) { sp.moveTo(x, ys); up.moveTo(x, yu) } else { sp.lineTo(x, ys); up.lineTo(x, yu) }
        }
        drawPath(sp, ToolTeal, style = Stroke(3.8f * s, join = StrokeJoin.Round))
        drawPath(up, Live, style = Stroke(3f * s, join = StrokeJoin.Round))
        val cur = (clock / 6f) % 1f
        val ci = (cur * (run.speed.size - 1)).toInt()
        drawCircle(Color.White, 8f * s, Offset((56f + 540f * cur) * s, yS(run.speed[ci].toDouble()) * s))
        drawCircle(Red, 6f * s, Offset((56f + 540f * cur) * s, yS(run.speed[ci].toDouble()) * s))
        lbl("motor speed (RPM)", 130f * s, 28f * s, 10f * s, ToolTeal); lbl("PWM drive from the controller", 160f * s, 182f * s, 10f * s, Live)
        lbl("0", 56f * s, 236f * s, 9f * s); lbl("6 s", 590f * s, 236f * s, 9f * s)
    }
    SchTiles("Speed before load" to "${run.before.roundToInt()} RPM", "Lowest after load" to "${run.dip.roundToInt()} RPM", "Speed at 6 s" to "${run.after.roundToInt()} RPM")
    SchTiles("Overshoot" to "${fxd(run.overshoot, 1)} %", "Error at the end" to "${abs(1500 - run.after).roundToInt()} RPM")
    if (ctrl >= 1) SchSlider("Proportional gain Kp", fx(kp), kp, 0.5f..12f, 0.5f) { kp = it }
    if (ctrl == 2) SchSlider("Integral gain Ki", fx(ki), ki, 0f..30f, 1f) { ki = it }
    HintText(
        when (ctrl) {
            0 -> "Open loop: the controller sets a fixed PWM and never looks at the speed, so any load drops the speed and nothing corrects it."
            1 -> "P control reacts to the error, but it needs an error to produce any drive, so a steady error always remains. Raising Kp shrinks it but can make the response ring."
            else -> "PI control adds an integral term that keeps growing while any error remains, so the final error goes to zero even after the load hits. Too much Ki causes overshoot and oscillation. The 40 ms sensor delay makes high gains unstable."
        }
    )
    HintText("Motor model: first-order, 3000 RPM at full drive, time constant 0.3 s. The load removes about 600 RPM of capability at 3 s. Integral wind-up is limited by stopping integration while the output is saturated.")
}

// =============================================================== Module 20: differential-drive robot

private class RobotSim {
    var x by mutableStateOf(300f)
    var y by mutableStateOf(150f)
    var th by mutableStateOf(0f)
    var tick by mutableStateOf(0)
    val trail = ArrayList<Offset>()
    fun reset() { x = 300f; y = 150f; th = 0f; trail.clear(); tick++ }
}

@Composable
internal fun DifferentialDriveSim() {
    var left by remember { mutableStateOf(60f) }
    var right by remember { mutableStateOf(60f) }
    var base by remember { mutableStateOf(40f) }
    val robot = remember { RobotSim() }
    val vl by rememberUpdatedState(left)
    val vr by rememberUpdatedState(right)
    val wb by rememberUpdatedState(base)
    LaunchedEffect(Unit) {
        var last = 0L
        var acc = 0f
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    val v = (vl + vr) / 2f * 0.8f
                    val omega = -(vr - vl) * 0.8f / wb
                    robot.th += omega * dt
                    robot.x = (robot.x + v * cos(robot.th) * dt).coerceIn(28f, 592f)
                    robot.y = (robot.y + v * sin(robot.th) * dt).coerceIn(28f, 262f)
                    acc += dt
                    if (acc > 0.06f) { acc = 0f; robot.trail.add(Offset(robot.x, robot.y)); if (robot.trail.size > 260) robot.trail.removeAt(0) }
                    robot.tick++
                }
                last = now
            }
        }
    }
    val v = (left + right) / 2f
    val omegaDeg = (right - left) * 0.8f / base * (180f / PI.toFloat())
    val radius = if (abs(right - left) < 0.5f) Double.POSITIVE_INFINITY else (base / 2.0) * (right + left) / (right - left)

    SchChips(listOf("Straight", "Gentle curve", "Spin in place", "Circle", "Stop"), -1) {
        when (it) { 0 -> { left = 60f; right = 60f }; 1 -> { left = 45f; right = 70f }; 2 -> { left = -50f; right = 50f }; 3 -> { left = 25f; right = 60f }; else -> { left = 0f; right = 0f } }
    }
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 290f)) {
        @Suppress("UNUSED_VARIABLE") val frame = robot.tick
        val s = size.width / 620f
        drawRoundRect(Color(0xFFEFF5F2), Offset(0f, 0f), Size(620f * s, 290f * s), CornerRadius(12f * s))
        for (i in 1 until 12) l(s, Color(0xFFDCE8E4), i * 51.6f, 0f, i * 51.6f, 290f, 1f)
        for (j in 1 until 6) l(s, Color(0xFFDCE8E4), 0f, j * 48f, 620f, j * 48f, 1f)
        val trail = robot.trail
        for (i in 1 until trail.size) {
            l(s, ToolTeal.copy(alpha = 0.15f + 0.6f * i / trail.size), trail[i - 1].x, trail[i - 1].y, trail[i].x, trail[i].y, 3f)
        }
        // instantaneous centre of curvature
        if (radius.isFinite() && abs(radius) < 260.0) {
            val nx = sin(robot.th); val ny = -cos(robot.th)
            val cx = robot.x + radius.toFloat() * nx; val cy = robot.y + radius.toFloat() * ny
            drawCircle(Live.copy(alpha = 0.7f), abs(radius).toFloat() * s, Offset(cx * s, cy * s), style = Stroke(1.8f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * s, 7f * s))))
            l(s, Live, cx - 7f, cy, cx + 7f, cy, 2.5f); l(s, Live, cx, cy - 7f, cx, cy + 7f, 2.5f)
        }
        val c = Offset(robot.x * s, robot.y * s)
        rotate(robot.th * 180f / PI.toFloat(), c) {
            val h = base / 2f
            drawRoundRect(Color(0xFF263238), Offset((robot.x - 24f) * s, (robot.y - h) * s), Size(48f * s, base * s), CornerRadius(8f * s))
            drawRoundRect(if (left >= 0) ToolTeal else Live, Offset((robot.x - 13f) * s, (robot.y - h - 6f) * s), Size(26f * s, 9f * s), CornerRadius(3f * s))
            drawRoundRect(if (right >= 0) ToolTeal else Live, Offset((robot.x - 13f) * s, (robot.y + h - 3f) * s), Size(26f * s, 9f * s), CornerRadius(3f * s))
            val arrow = Path().apply {
                moveTo((robot.x + 28f) * s, robot.y * s); lineTo((robot.x + 8f) * s, (robot.y - 10f) * s); lineTo((robot.x + 8f) * s, (robot.y + 10f) * s); close()
            }
            drawPath(arrow, Color.White)
            drawCircle(Color(0xFF94A3B8), 5f * s, Offset((robot.x - 20f) * s, robot.y * s))
        }
        lbl("top view · arena", 70f * s, 280f * s, 10f * s, ToolMuted)
    }

    SchTiles("Forward speed" to "${fx(v, 0)} %", "Turn rate" to "${fx(omegaDeg, 0)} °/s", "Turning radius" to if (radius.isInfinite()) "straight" else if (abs(right + left) < 0.5f) "pivot (0)" else "${sig(abs(radius), 3)} units")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { TextButton(onClick = { robot.reset() }) { Text("Reset position and trail") } }
    SchSlider("Left wheel", "${left.roundToInt()} %", left, -100f..100f, 5f) { left = it }
    SchSlider("Right wheel", "${right.roundToInt()} %", right, -100f..100f, 5f) { right = it }
    SchSlider("Wheel base (distance between wheels)", "${base.roundToInt()} units", base, 24f..60f, 2f) { base = it }
    HintText("Differential drive: v = (vR + vL) ÷ 2 and ω = (vR − vL) ÷ L. Equal speeds drive straight, opposite speeds spin on the spot, and unequal speeds trace an arc around the instantaneous centre of curvature (the orange cross) at radius R = (L ÷ 2)(vR + vL) ÷ (vR − vL).")
    HintText("A wider wheel base turns more slowly for the same speed difference. Real robots also slip, and encoder or gyro feedback is needed to correct drift. The robot stops at the arena wall in this model.")
}

// =============================================================== Module 21: sensor fusion and path planning

private class FusionRun(val truth: FloatArray, val accel: FloatArray, val gyro: FloatArray, val fused: FloatArray, val rmsA: Double, val rmsG: Double, val rmsF: Double)

private fun runFusion(alpha: Double, accelNoise: Double, gyroBias: Double): FusionRun {
    val n = 500; val dt = 0.02
    val tr = FloatArray(n); val ac = FloatArray(n); val gy = FloatArray(n); val fu = FloatArray(n)
    var g = 0.0; var f = 0.0
    var sa = 0.0; var sg = 0.0; var sf = 0.0
    for (i in 0 until n) {
        val t = i * dt
        val truth = 30.0 * sin(2.0 * PI * 0.2 * t)
        val rate = 30.0 * 2.0 * PI * 0.2 * cos(2.0 * PI * 0.2 * t) + gyroBias + 0.4 * hash(i * 2 + 1)
        val accel = truth + accelNoise * 1.7 * hash(i)
        if (i > 0) { g += rate * dt; f = alpha * (f + rate * dt) + (1.0 - alpha) * accel } else { g = truth; f = truth }
        tr[i] = truth.toFloat(); ac[i] = accel.toFloat(); gy[i] = g.toFloat(); fu[i] = f.toFloat()
        sa += (accel - truth).pow(2); sg += (g - truth).pow(2); sf += (f - truth).pow(2)
    }
    return FusionRun(tr, ac, gy, fu, sqrt(sa / n), sqrt(sg / n), sqrt(sf / n))
}

private const val GC = 12
private const val GR = 7
private class PlanRun(val path: List<Int>, val explored: Set<Int>)

private fun plan(blocked: List<Boolean>, start: Int, goal: Int, useAStar: Boolean): PlanRun {
    val dist = IntArray(GC * GR) { Int.MAX_VALUE }
    val prev = IntArray(GC * GR) { -1 }
    val explored = LinkedHashSet<Int>()
    fun h(i: Int) = if (useAStar) abs(i % GC - goal % GC) + abs(i / GC - goal / GC) else 0
    val pq = PriorityQueue<Pair<Int, Int>>(compareBy<Pair<Int, Int>>({ it.first }, { it.second }))
    dist[start] = 0; pq.add((0 + h(start)) to start)
    var found = false
    while (pq.isNotEmpty()) {
        val (_, cur) = pq.poll()!!
        if (cur in explored) continue
        explored.add(cur)
        if (cur == goal) { found = true; break }
        val cx = cur % GC; val cy = cur / GC
        for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
            val nx = cx + dx; val ny = cy + dy
            if (nx !in 0 until GC || ny !in 0 until GR) continue
            val ni = ny * GC + nx
            if (blocked[ni] || dist[cur] + 1 >= dist[ni]) continue
            dist[ni] = dist[cur] + 1; prev[ni] = cur
            pq.add((dist[ni] + h(ni)) to ni)
        }
    }
    val path = ArrayList<Int>()
    if (found) { var c = goal; while (c != -1) { path.add(0, c); c = prev[c] } }
    return PlanRun(path, explored)
}

@Composable
internal fun FusionPlannerSim() {
    // -------- complementary filter
    var alpha by remember { mutableStateOf(0.98f) }
    var accelNoise by remember { mutableStateOf(6f) }
    var bias by remember { mutableStateOf(2f) }
    val fr = remember(alpha, accelNoise, bias) { runFusion(alpha.toDouble(), accelNoise.toDouble(), bias.toDouble()) }
    Text("Sensor fusion: tilt from a gyroscope and an accelerometer", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 240f)) {
        val s = size.width / 620f
        plotBox(s, 56f, 10f, 540f, 190f)
        fun yOf(d: Float) = 10f + 190f * (0.5f - d / 100f)
        l(s, Grey, 56f, yOf(0f), 596f, yOf(0f), 1.5f)
        fun trace(color: Color, w: Float, a: FloatArray) {
            val p = Path()
            for (i in a.indices) {
                val x = (56f + 540f * i / (a.size - 1)) * s
                val y = yOf(a[i].coerceIn(-48f, 48f)) * s
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            drawPath(p, color, style = Stroke(w * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        trace(Color(0xFFCBD5D1), 1.6f, fr.accel); trace(Live, 2.4f, fr.gyro); trace(PartInk, 2.2f, fr.truth); trace(ToolTeal, 3.8f, fr.fused)
        lbl("true angle", 100f * s, 224f * s, 10f * s, PartInk); lbl("accelerometer (noisy)", 200f * s, 224f * s, 10f * s, ToolMuted)
        lbl("gyro only (drifts)", 330f * s, 224f * s, 10f * s, Live); lbl("fused", 420f * s, 224f * s, 10f * s, ToolTeal)
        lbl("10 s", 590f * s, 224f * s, 10f * s); lbl("+48°", 36f * s, 22f * s, 9f * s); lbl("−48°", 36f * s, 200f * s, 9f * s)
    }
    SchTiles("Accelerometer error" to "${fxd(fr.rmsA, 1)}° rms", "Gyro-only error" to "${fxd(fr.rmsG, 1)}° rms", "Fused error" to "${fxd(fr.rmsF, 1)}° rms")
    SchSlider("Filter weight α (trust in gyro)", fx(alpha, 3), alpha, 0.5f..0.995f, 0.005f) { alpha = it }
    SchSlider("Accelerometer noise", "${accelNoise.roundToInt()}°", accelNoise, 0f..15f, 1f) { accelNoise = it }
    SchSlider("Gyro bias", "${fx(bias)} °/s", bias, 0f..6f, 0.5f) { bias = it }
    HintText("angle = α × (angle + gyro × dt) + (1 − α) × accelerometer. The gyro is smooth but its small bias integrates into drift. The accelerometer has no drift but is noisy. The filter trusts the gyro for fast changes and the accelerometer for the long-term average. α near 1 trusts the gyro more.")

    // -------- grid path planning
    var algo by remember { mutableStateOf(1) }
    val blocked = remember { mutableStateListOf<Boolean>().apply { repeat(GC * GR) { add(false) } } }
    val start = 3 * GC + 0
    val goal = 3 * GC + (GC - 1)
    val key = blocked.toList()
    val result = remember(key, algo) { plan(key, start, goal, algo == 1) }
    var walker by remember { mutableStateOf(0f) }
    Text("Path planning: the robot finds a route around obstacles", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    SchChips(listOf("Breadth-first (blind)", "A* (guided by distance)"), algo) { algo = it }
    val gridClock = rememberSchClock()
    Canvas(
        Modifier
            .fillMaxWidth().paper()
            .aspectRatio(GC.toFloat() / GR)
            .pointerInput(Unit) {
                detectTapGestures { p ->
                    val cellPx = size.width / GC.toFloat()
                    val col = (p.x / cellPx).toInt().coerceIn(0, GC - 1)
                    val row = (p.y / cellPx).toInt().coerceIn(0, GR - 1)
                    val idx = row * GC + col
                    if (idx != start && idx != goal) blocked[idx] = !blocked[idx]
                }
            }
    ) {
        val clock = gridClock.t
        val s = size.width / 620f
        val cw = 620f / GC
        for (i in 0 until GC * GR) {
            val cx = i % GC; val cy = i / GC
            val color = when {
                i == start -> Brand.correct
                i == goal -> Color(0xFFFEE2E2)
                blocked[i] -> Color(0xFF334155)
                i in result.explored -> Color(0xFFBFE3F5)
                else -> Color.White
            }
            drawRect(color, Offset(cx * cw * s, cy * cw * s), Size(cw * s, cw * s))
            drawRect(Color(0xFFDCE8E4), Offset(cx * cw * s, cy * cw * s), Size(cw * s, cw * s), style = Stroke(1f * s))
        }
        lbl("START", (0.5f * cw) * s, (start / GC * cw + cw / 2f + 4f) * s, 9f * s, ToolTeal)
        lbl("GOAL", ((GC - 0.5f) * cw) * s, (goal / GC * cw + cw / 2f + 4f) * s, 9f * s, Red)
        if (result.path.size > 1) {
            val pts = result.path.map { Offset(((it % GC) + 0.5f) * cw * s, ((it / GC) + 0.5f) * cw * s) }
            for (i in 1 until pts.size) drawLine(ToolTeal, pts[i - 1], pts[i], strokeWidth = 5f * s, cap = StrokeCap.Round)
            val pos = (clock * 4f) % (pts.size - 1)
            val i0 = pos.toInt().coerceIn(0, pts.size - 2)
            val p = pts[i0] + (pts[i0 + 1] - pts[i0]) * (pos - i0)
            drawCircle(Color.White, 12f * s, p); drawCircle(Live, 9f * s, p)
        }
    }
    SchTiles("Route length" to if (result.path.isEmpty()) "no route" else "${result.path.size - 1} steps", "Cells examined" to "${result.explored.size}", "Result" to if (result.path.isEmpty()) "BLOCKED" else "Path found")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { for (i in blocked.indices) blocked[i] = false }) { Text("Clear obstacles") }
        TextButton(onClick = {
            for (i in blocked.indices) blocked[i] = (i != start && i != goal) && (abs(hash(i * 7 + 3)) > 0.62)
        }) { Text("Random obstacles") }
    }
    HintText("Tap a cell to place or remove an obstacle. Breadth-first search spreads in every direction until it reaches the goal. A* uses the straight-line (Manhattan) distance to the goal to search mostly toward it, so it examines far fewer cells and still finds a shortest route.")
    HintText("Real robots plan on a map built from noisy sensors, so they re-plan as new obstacles appear and treat the map as probabilistic. The grid here moves in four directions only.")
}

// =============================================================== Module 22: wireless link and IoT battery life

private class Radio(val name: String, val txDbm: Double, val pl1m: Double, val n: Double, val wall: Double, val sens: Double, val rate: String)

@Composable
internal fun IotWirelessSim() {
    var radio by remember { mutableStateOf(0) }
    var distExp by remember { mutableStateOf(1.5f) }
    var walls by remember { mutableStateOf(1f) }
    val radios = listOf(
        Radio("Wi-Fi 2.4 GHz", 15.0, 40.0, 3.0, 5.0, -85.0, "up to ~54 Mbit/s"),
        Radio("Bluetooth LE", 0.0, 40.0, 3.0, 5.0, -95.0, "about 1 Mbit/s"),
        Radio("LoRa (sub-GHz)", 14.0, 31.0, 2.7, 3.0, -130.0, "low, 0.3–5 kbit/s")
    )
    val r = radios[radio]
    val d = 10.0.pow(distExp.toDouble())
    val wallN = walls.roundToInt()
    val rssi = r.txDbm - r.pl1m - 10.0 * r.n * log10(max(d, 1.0)) - wallN * r.wall
    val margin = rssi - r.sens
    val loss = 1.0 / (1.0 + exp(margin / 2.5))
    val maxRange = 10.0.pow((r.txDbm - r.pl1m - wallN * r.wall - r.sens) / (10.0 * r.n))
    val bars = when { margin > 25 -> 4; margin > 15 -> 3; margin > 7 -> 2; margin > 0 -> 1; else -> 0 }

    SchChips(radios.map { it.name }, radio) { radio = it }
    SchCanvas(620f / 190f) { s, clock ->
        // device and gateway
        drawRoundRect(Color(0xFF263238), Offset(40f * s, 70f * s), Size(60f * s, 50f * s), CornerRadius(8f * s))
        lbl("sensor node", 70f * s, 140f * s, 10f * s, ToolInk)
        drawRoundRect(ToolTeal, Offset(520f * s, 60f * s), Size(70f * s, 70f * s), CornerRadius(8f * s))
        lbl("gateway", 555f * s, 150f * s, 10f * s, ToolInk)
        for (i in 0..2) drawArc(Color.White.copy(alpha = 0.9f), -40f, 80f, false, Offset((545f - 10f - i * 10f) * s, (95f - 10f - i * 10f) * s), Size((20f + i * 20f) * s, (20f + i * 20f) * s), style = Stroke(2.5f * s, cap = StrokeCap.Round))
        // walls between them
        for (i in 0 until wallN) {
            val x = 160f + (i + 1) * (320f / (wallN + 1))
            drawRect(Color(0xFF94A3B8), Offset((x - 5f) * s, 30f * s), Size(10f * s, 130f * s))
        }
        l(s, Grey, 100f, 95f, 520f, 95f, 1.5f)
        // packets in flight; weak links lose some of them
        for (j in 0..3) {
            val idx = (clock * 0.8f + j * 0.25f)
            val k = idx.toInt() * 4 + j
            val frac = idx % 1f
            val dropped = (hash(k) + 1.0) / 2.0 < loss
            val x = 100f + 420f * if (dropped) frac * 0.55f else frac
            val a = if (dropped) (1f - frac * 1.2f).coerceIn(0f, 1f) else 1f
            drawCircle((if (dropped) Red else Live).copy(alpha = a), 7f * s, Offset(x * s, 95f * s))
        }
        for (b in 0..3) drawRect(if (b < bars) ToolTeal else Color(0xFFCBD5D1), Offset((300f + b * 14f) * s, (170f - 8f * (b + 1)) * s), Size(9f * s, 8f * (b + 1) * s))
        lbl("${fxd(d, 0)} m, $wallN wall${if (wallN == 1) "" else "s"}", 310f * s, 22f * s, 12f * s, ToolInk)
    }
    SchTiles("Signal (RSSI)" to "${fxd(rssi, 0)} dBm", "Link margin" to "${fxd(margin, 0)} dB", "Packets lost" to "${fxd(loss * 100, 0)} %")
    SchTiles("Range with these walls" to if (maxRange >= 1000) "${fxd(maxRange / 1000, 1)} km" else "${fxd(maxRange, 0)} m", "Data rate" to r.rate)
    SchSlider("Distance", if (d >= 1000) "${fxd(d / 1000, 2)} km" else "${fxd(d, 0)} m", distExp, 0f..3.3f, 0.05f) { distExp = it }
    SchSlider("Walls between", "$wallN", walls, 0f..6f, 1f) { walls = it }
    HintText("Received power = transmit power − path loss − wall losses. Path loss grows with 10 × n × log₁₀(distance), with n about 3 indoors. The margin above the receiver sensitivity decides how many packets survive. LoRa trades speed for a very sensitive receiver, so it reaches much farther.")

    // -------- IoT node battery life
    var sleepMode by remember { mutableStateOf(1) }
    var intervalExp by remember { mutableStateOf(2f) }
    var activeS by remember { mutableStateOf(2f) }
    var activeMa by remember { mutableStateOf(80f) }
    var sleepUa by remember { mutableStateOf(20f) }
    var batMah by remember { mutableStateOf(2000f) }
    val interval = 10.0.pow(intervalExp.toDouble())
    val activeT = min(activeS.toDouble(), interval)
    val avgMa = if (sleepMode == 0) activeMa.toDouble() else (activeMa * activeT + sleepUa / 1000.0 * (interval - activeT)) / interval
    val days = batMah / avgMa / 24.0
    Text("IoT node: how long will the battery last?", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    SchChips(listOf("Always awake", "Deep sleep between readings"), sleepMode) { sleepMode = it }
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 150f)) {
        val s = size.width / 620f
        plotBox(s, 56f, 10f, 540f, 100f)
        val p = Path()
        val cycles = 3
        val onFrac = if (sleepMode == 0) 1.0 else min(1.0, max(0.06, activeT / interval))
        p.moveTo(56f * s, 110f * s)
        for (c in 0 until cycles) {
            val x0 = 56f + 540f * c / cycles
            val w = 540f / cycles
            val xa = x0 + w * 0.08f
            val xb = xa + w * onFrac.toFloat().coerceAtMost(0.84f)
            val sleepY = 110f - 4f
            if (sleepMode == 0) { p.lineTo(x0 * s, 20f * s); p.lineTo((x0 + w) * s, 20f * s) }
            else { p.lineTo(xa * s, sleepY * s); p.lineTo(xa * s, 20f * s); p.lineTo(xb * s, 20f * s); p.lineTo(xb * s, sleepY * s); p.lineTo((x0 + w) * s, sleepY * s) }
        }
        drawPath(p, ToolTeal, style = Stroke(3.5f * s, join = StrokeJoin.Round))
        lbl("current drawn over time (3 cycles)", 326f * s, 130f * s, 10f * s, ToolMuted)
        lbl("${sig(activeMa.toDouble())} mA", 34f * s, 26f * s, 10f * s); lbl("~0", 34f * s, 108f * s, 10f * s)
    }
    SchTiles("Average current" to if (avgMa >= 1.0) "${sig(avgMa, 3)} mA" else "${sig(avgMa * 1000, 3)} µA", "Battery life" to if (days >= 365) "${fxd(days / 365, 1)} years" else if (days >= 2) "${fxd(days, 0)} days" else "${fxd(days * 24, 0)} hours")
    SchSlider("Time between readings", if (interval >= 3600) "${fxd(interval / 3600, 1)} h" else if (interval >= 60) "${fxd(interval / 60, 1)} min" else "${fxd(interval, 0)} s", intervalExp, 0f..3.6f, 0.05f) { intervalExp = it }
    SchSlider("Awake time per reading", "${fx(activeS)} s", activeS, 0.2f..5f, 0.2f) { activeS = it }
    SchSlider("Awake current", "${activeMa.roundToInt()} mA", activeMa, 20f..250f, 10f) { activeMa = it }
    SchSlider("Deep-sleep current", "${sleepUa.roundToInt()} µA", sleepUa, 5f..1000f, 5f) { sleepUa = it }
    SchSlider("Battery capacity", "${batMah.roundToInt()} mAh", batMah, 500f..5000f, 100f) { batMah = it }
    HintText("Average current = (awake current × awake time + sleep current × sleep time) ÷ interval. Most of the energy goes into the short awake bursts (Wi-Fi connect and send), so cut the awake time and wake up less often. Development boards often draw far more in sleep than a bare module because of their USB chip and LEDs.")
}

// =============================================================== Module 23: logic gates and logic levels

private fun gateOut(kind: Int, a: Boolean, b: Boolean): Boolean = when (kind) {
    0 -> a && b
    1 -> a || b
    2 -> !a
    3 -> !(a && b)
    4 -> !(a || b)
    5 -> a != b
    else -> a == b
}

private fun DrawScope.drawGate(kind: Int, cx: Float, cy: Float, s: Float, color: Color) {
    val body = Path()
    val bubble: Float
    when (kind) {
        0, 3 -> {
            body.moveTo((cx - 40f) * s, (cy - 30f) * s); body.lineTo(cx * s, (cy - 30f) * s)
            body.arcTo(Rect((cx - 30f) * s, (cy - 30f) * s, (cx + 30f) * s, (cy + 30f) * s), -90f, 180f, false)
            body.lineTo((cx - 40f) * s, (cy + 30f) * s); body.close()
            bubble = cx + 36f
        }
        1, 4, 5, 6 -> {
            body.moveTo((cx - 40f) * s, (cy - 30f) * s)
            body.quadraticBezierTo((cx + 10f) * s, (cy - 30f) * s, (cx + 40f) * s, cy * s)
            body.quadraticBezierTo((cx + 10f) * s, (cy + 30f) * s, (cx - 40f) * s, (cy + 30f) * s)
            body.quadraticBezierTo((cx - 20f) * s, cy * s, (cx - 40f) * s, (cy - 30f) * s)
            body.close()
            bubble = cx + 46f
        }
        else -> {
            body.moveTo((cx - 30f) * s, (cy - 26f) * s); body.lineTo((cx - 30f) * s, (cy + 26f) * s); body.lineTo((cx + 26f) * s, cy * s); body.close()
            bubble = cx + 32f
        }
    }
    drawPath(body, Color.White)
    drawPath(body, color, style = Stroke(3.5f * s, join = StrokeJoin.Round))
    if (kind == 5 || kind == 6) {
        val extra = Path().apply { moveTo((cx - 48f) * s, (cy - 30f) * s); quadraticBezierTo((cx - 28f) * s, cy * s, (cx - 48f) * s, (cy + 30f) * s) }
        drawPath(extra, color, style = Stroke(3.5f * s, cap = StrokeCap.Round))
    }
    if (kind == 2 || kind == 3 || kind == 4 || kind == 6) {
        drawCircle(Color.White, 6f * s, Offset(bubble * s, cy * s)); drawCircle(color, 6f * s, Offset(bubble * s, cy * s), style = Stroke(3f * s))
    }
}

@Composable
internal fun LogicGateSim() {
    var kind by remember { mutableStateOf(0) }
    var vccIdx by remember { mutableStateOf(1) }
    var aVolts by remember { mutableStateOf(5f) }
    var b by remember { mutableStateOf(1) }
    val names = listOf("AND", "OR", "NOT", "NAND", "NOR", "XOR", "XNOR")
    val chips = listOf("74HC08", "74HC32", "74HC04", "74HC00", "74HC02", "74HC86", "74HC86 + 74HC04")
    val vcc = if (vccIdx == 0) 3.3 else 5.0
    val vil = 0.3 * vcc
    val vih = 0.7 * vcc
    val av = min(aVolts.toDouble(), vcc)
    val aLevel = when { av <= vil -> 0; av >= vih -> 1; else -> -1 }
    val bOn = b == 1
    val out: Boolean? = if (aLevel < 0) null else gateOut(kind, aLevel == 1, bOn)
    val twoInputs = kind != 2

    SchChips(names.take(4), if (kind < 4) kind else -1) { kind = it }
    SchChips(names.drop(4), if (kind >= 4) kind - 4 else -1) { kind = it + 4 }

    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 250f)) {
        val s = size.width / 620f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val cy = 100f
        val gx = 290f
        val inY = if (twoInputs) listOf(cy - 16f, cy + 16f) else listOf(cy)
        // input wires
        val aCol = when (aLevel) { 1 -> Live; 0 -> PartInk; else -> Red }
        l(s, aCol, 150f, inY[0], gx - 40f, inY[0], 4f)
        if (twoInputs) l(s, if (bOn) Live else PartInk, 150f, inY[1], gx - 40f, inY[1], 4f)
        if (kind == 2) l(s, aCol, gx - 40f, inY[0], gx - 30f, inY[0], 4f)
        drawGate(kind, gx, cy, s, PartInk)
        val tip = when (kind) { 0 -> gx + 30f; 1, 5 -> gx + 40f; 2 -> gx + 38f; 3 -> gx + 42f; else -> gx + 52f }
        val outCol = if (out == true) Live else PartInk
        l(s, outCol, tip, cy, 450f, cy, 4f)
        // output lamp
        if (out == true) for (i in 3 downTo 1) drawCircle(Color(0xFFFACC15).copy(alpha = 0.16f), (14f + i * 9f) * s, o(485f, cy))
        drawCircle(if (out == true) Color(0xFFFACC15) else Color(0xFFE2E8F0), 20f * s, o(485f, cy)); drawCircle(PartInk, 20f * s, o(485f, cy), style = Stroke(3f * s))
        lbl(if (out == null) "?" else if (out) "1" else "0", 485f * s, (cy + 6f) * s, 18f * s, PartInk)
        // input badges
        for ((i, y) in inY.withIndex()) {
            val lvl = if (i == 0) aLevel else (if (bOn) 1 else 0)
            drawCircle(if (lvl == 1) Live else if (lvl == 0) Color(0xFFE2E8F0) else Red.copy(alpha = 0.5f), 17f * s, o(130f, y)); drawCircle(PartInk, 17f * s, o(130f, y), style = Stroke(3f * s))
            lbl(if (lvl < 0) "?" else "$lvl", 130f * s, (y + 5f) * s, 14f * s, PartInk)
            lbl(if (i == 0) "A" else "B", 98f * s, (y + 5f) * s, 13f * s, ToolInk)
        }
        lbl(names[kind], gx * s, 48f * s, 16f * s, ToolInk)
        // truth table with the active row highlighted
        val rows = if (twoInputs) listOf(false to false, false to true, true to false, true to true) else listOf(false to false, true to false)
        lbl("A", 150f * s, 168f * s, 11f * s, ToolMuted); if (twoInputs) lbl("B", 190f * s, 168f * s, 11f * s, ToolMuted); lbl("Y", 240f * s, 168f * s, 11f * s, ToolMuted)
        rows.forEachIndexed { i, (ra, rb) ->
            val y = 184f + i * 15f
            val active = aLevel >= 0 && ((aLevel == 1) == ra) && (!twoInputs || bOn == rb)
            if (active) drawRoundRect(Color(0xFFD7F5E6), o(136f, y - 11f), Size(125f * s, 15f * s), CornerRadius(4f * s))
            lbl(if (ra) "1" else "0", 150f * s, (y) * s, 11f * s, ToolInk)
            if (twoInputs) lbl(if (rb) "1" else "0", 190f * s, y * s, 11f * s, ToolInk)
            lbl(if (gateOut(kind, ra, rb)) "1" else "0", 240f * s, y * s, 11f * s, ToolTeal)
        }
        lbl(chips[kind], 450f * s, 215f * s, 11f * s, ToolMuted)
        lbl("logic IC: pin 14 = Vcc, pin 7 = GND", 450f * s, 232f * s, 10f * s, ToolMuted)
    }

    SchTiles("Input A reads as" to when (aLevel) { 1 -> "logic 1"; 0 -> "logic 0"; else -> "UNDEFINED" }, "Output Y" to (out?.let { if (it) "HIGH ($vcc V)" else "LOW (0 V)" } ?: "unpredictable"), "Thresholds" to "≤ ${fxd(vil, 2)} V = 0, ≥ ${fxd(vih, 2)} V = 1")
    SchChips(listOf("3.3 V logic", "5 V logic"), vccIdx) { vccIdx = it }
    SchSlider("Input A voltage", "${fxd(av, 2)} V", aVolts.coerceAtMost(vcc.toFloat()), 0f..vcc.toFloat(), 0.1f) { aVolts = it }
    if (twoInputs) SchChips(listOf("B = 0", "B = 1"), b) { b = it }
    HintText(
        if (aLevel < 0) "Between ${fxd(vil, 2)} V and ${fxd(vih, 2)} V the input is in the forbidden zone: the gate may output anything and both its transistors conduct, wasting current. Real inputs must be driven firmly to a valid level, which is why floating inputs need pull-up or pull-down resistors."
        else "A CMOS gate (74HC series) reads anything below 30% of Vcc as 0 and anything above 70% as 1. The truth table row matching the current inputs is highlighted."
    )
    HintText("NAND and NOR are universal: any other gate can be built from NAND gates alone, which is why they are the workhorses of digital design. Tie unused inputs to Vcc or GND, never leave them floating.")
}
