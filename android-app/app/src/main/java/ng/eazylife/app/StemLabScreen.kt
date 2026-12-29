package ng.eazylife.app

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/*
 * Native port of stem-lab.html: three small simulations (LED, DC motor, ultrasonic sensor),
 * a progress tracker and a one-question challenge. All maths matches js/stem-lab.js.
 */

private val Amber = Color(0xFFFACC15)
private val WireGrey = Color(0xFFB8C4C1)
private val LiveOrange = Color(0xFFF59E0B)

private fun f1(x: Float) = String.format(Locale.US, "%.1f", x)
private fun thousands(n: Int) = String.format(Locale.US, "%,d", n)
private fun snap(v: Float, step: Float) = (v / step).roundToInt() * step

// ---------- state holders (kept at screen level so values survive switching stations) ----------

private class LedState {
    var voltage by mutableStateOf(5f)
    var resistance by mutableStateOf(300f)
    var powered by mutableStateOf(true)
    fun reset() { voltage = 5f; resistance = 300f; powered = true }
}

private class MotorState {
    var duty by mutableStateOf(60f)
    var supply by mutableStateOf(12f)
    var powered by mutableStateOf(true)
    fun reset() { duty = 60f; supply = 12f; powered = true }
}

private class SensorState {
    var distance by mutableStateOf(30f)
    var phase by mutableStateOf(0) // 0 ready, 1 transmitting, 2 echo received
    var job: Job? = null
}

// ---------- main screen ----------

@Composable
fun StemLabScreen(padding: PaddingValues, onBack: () -> Unit, onOpenPlayground: () -> Unit) {
    var station by remember { mutableStateOf("led") }
    var explored by remember { mutableStateOf(setOf<String>()) }
    val led = remember { LedState() }
    val motor = remember { MotorState() }
    val sensor = remember { SensorState() }
    val explore: (String) -> Unit = { explored = explored + it }

    ToolScaffold(
        padding = padding,
        title = "Interactive STEM Lab",
        subtitle = "Each station is a small simulation. Change a control and watch what happens.",
        backLabel = "STEM learning",
        onBack = onBack
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = station == "led", onClick = { station = "led" }, label = { Text("Light an LED") })
            FilterChip(selected = station == "motor", onClick = { station = "motor" }, label = { Text("Control a motor") })
            FilterChip(selected = station == "sensor", onClick = { station = "sensor" }, label = { Text("Measure distance") })
        }

        when (station) {
            "led" -> LedPanel(led, explore)
            "motor" -> MotorPanel(motor, explore)
            else -> SensorPanel(sensor, explore)
        }

        ToolCard("Your lab progress") {
            Text("${explored.size} of 3 stations explored", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Box(Modifier.fillMaxWidth().height(8.dp).background(Brand.pale, RoundedCornerShape(4.dp))) {
                Box(Modifier.fillMaxWidth(explored.size / 3f).height(8.dp).background(ToolTeal, RoundedCornerShape(4.dp)))
            }
            HintText("Visit each station and use its controls to complete your first lab session.")
        }

        ChallengeCard()

        ToolCard("Explore the playground", "Explore all 54 interactive Arduino project simulations, including robotics, sensors and control systems.") {
            Button(onClick = onOpenPlayground, modifier = Modifier.fillMaxWidth()) { Text("Open Project Playground") }
        }
    }
}

// ---------- shared small pieces ----------

@Composable
private fun LabSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    onChange: (Float) -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Brand.ink, fontSize = 13.sp)
            Text(valueText, color = Brand.teal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = value, onValueChange = { onChange(snap(it, step)) }, valueRange = range)
    }
}

@Composable
private fun StatusBadge(text: String) {
    Text(
        text,
        color = Brand.teal,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.background(Brand.pale, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun MetricRow(items: List<Pair<String, String>>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (label, value) -> ResultTile(label, value, Modifier.weight(1f)) }
    }
}

@Composable
private fun LearningNote(text: String, modelNote: String) {
    Column(
        Modifier.fillMaxWidth().background(Brand.pale, RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text("What is happening?", color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(text, color = Brand.ink, fontSize = 12.sp, lineHeight = 17.sp)
        Text("Model note: $modelNote", color = Brand.muted, fontSize = 10.sp, lineHeight = 14.sp)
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

// ---------- experiment 1: LED ----------

@Composable
private fun LedPanel(led: LedState, explore: (String) -> Unit) {
    val currentMa = if (led.powered) max(0f, (led.voltage - 2f) / led.resistance * 1000f) else 0f
    val brightness = (currentMa / 20f * 100f).coerceIn(0f, 100f)
    val conducting = currentMa > 0f
    val explanation = when {
        !led.powered -> "The switch is open. No current flows around the circuit, so the LED is off."
        led.voltage <= 2f -> "The supply voltage is not greater than the LED forward voltage. There is no current in this simplified model."
        currentMa > 20f -> "The current is above 20 mA, which may exceed the rating of many small indicator LEDs. Increase the resistance to protect the LED."
        currentMa < 2f -> "Only a small current flows. The LED may be very dim. Try reducing the resistor value carefully."
        else -> "The resistor limits current. With ${f1(led.voltage)} V and ${led.resistance.roundToInt()} Ω, approximately ${f1(currentMa)} mA flows through the LED."
    }

    ToolCard("Build an LED circuit", "Discover how voltage, resistance and current work together.") {
        StatusBadge(if (conducting) "POWER ON" else "NO CURRENT")
        LedCircuit(brightness, conducting, f1(led.voltage))
        MetricRow(
            listOf(
                "Current" to "${f1(currentMa)} mA",
                "LED voltage" to "${if (conducting) "2.0" else "0.0"} V",
                "Brightness" to "${brightness.roundToInt()} %"
            )
        )
        LabSlider("Supply voltage", "${f1(led.voltage)} V", led.voltage, 0f..12f, 0.5f) { led.voltage = it; explore("led") }
        LabSlider("Resistor value", "${thousands(led.resistance.roundToInt())} Ω", led.resistance, 100f..2000f, 50f) { led.resistance = it; explore("led") }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { led.powered = !led.powered; explore("led") }) {
                Text(if (led.powered) "Switch power off" else "Switch power on")
            }
            TextButton(onClick = { led.reset(); explore("led") }) { Text("Reset") }
        }
        HintText("LED forward voltage: 2.0 V")
        LearningNote(explanation, "simplified LED with a constant 2.0 V forward drop. Real LEDs have current and thermal limits.")
    }
}

@Composable
private fun LedCircuit(brightness: Float, conducting: Boolean, supplyText: String) {
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 230f)) {
        val s = size.width / 620f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val stroke = Stroke(width = 4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val wire = Path().apply {
            moveTo(80f * s, 108f * s); lineTo(80f * s, 48f * s); lineTo(540f * s, 48f * s); lineTo(540f * s, 108f * s)
            moveTo(540f * s, 142f * s); lineTo(540f * s, 190f * s); lineTo(80f * s, 190f * s); lineTo(80f * s, 142f * s)
        }
        drawPath(wire, WireGrey, style = stroke)
        if (conducting) drawPath(wire, LiveOrange, alpha = 0.9f, style = stroke)

        // battery
        drawLine(ToolInk, o(65f, 108f), o(95f, 108f), strokeWidth = 5f * s, cap = StrokeCap.Round)
        drawLine(ToolInk, o(71f, 142f), o(89f, 142f), strokeWidth = 5f * s, cap = StrokeCap.Round)
        label("${supplyText}V SUPPLY", 80f * s, 166f * s, 11f * s)

        // resistor
        drawRoundRect(Color.White, o(260f, 34f), Size(100f * s, 28f * s), CornerRadius(6f * s))
        drawRoundRect(ToolTeal, o(260f, 34f), Size(100f * s, 28f * s), CornerRadius(6f * s), style = Stroke(2.5f * s))
        val zig = Path().apply {
            moveTo(270f * s, 48f * s)
            relativeLineTo(12f * s, -9f * s); relativeLineTo(12f * s, 18f * s); relativeLineTo(12f * s, -18f * s)
            relativeLineTo(12f * s, 18f * s); relativeLineTo(12f * s, -18f * s); relativeLineTo(12f * s, 9f * s)
        }
        drawPath(zig, ToolTeal, style = Stroke(2.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        label("RESISTOR", 310f * s, 22f * s, 11f * s)

        // LED lamp
        val b = brightness / 100f
        drawCircle(Amber.copy(alpha = b * 0.6f), 34f * s, o(540f, 125f))
        drawCircle(if (conducting) Amber else Color(0xFF475569), 17f * s, o(540f, 125f))
        drawLine(Color(0x66000000), o(532f, 117f), o(548f, 133f), strokeWidth = 2f * s)
        drawLine(Color(0x66000000), o(548f, 117f), o(532f, 133f), strokeWidth = 2f * s)
        val ray = Amber.copy(alpha = b)
        drawLine(ray, o(520f, 92f), o(511f, 82f), strokeWidth = 3f * s, cap = StrokeCap.Round)
        drawLine(ray, o(540f, 87f), o(540f, 73f), strokeWidth = 3f * s, cap = StrokeCap.Round)
        drawLine(ray, o(560f, 92f), o(569f, 82f), strokeWidth = 3f * s, cap = StrokeCap.Round)
        label("LED", 540f * s, 169f * s, 11f * s)
        label("SERIES CIRCUIT", 310f * s, 215f * s, 11f * s)

        // current arrow
        if (conducting) {
            val arrow = Path().apply {
                moveTo(180f * s, 48f * s); lineTo(225f * s, 48f * s)
                moveTo(215f * s, 41f * s); lineTo(225f * s, 48f * s); lineTo(215f * s, 55f * s)
            }
            drawPath(arrow, LiveOrange, style = Stroke(3f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

// ---------- experiment 2: DC motor ----------

@Composable
private fun MotorPanel(motor: MotorState, explore: (String) -> Unit) {
    val duty = motor.duty.roundToInt()
    val supply = motor.supply.roundToInt()
    val averageVoltage = if (motor.powered) duty / 100f * supply else 0f
    val rpm = (3000f * averageVoltage / 12f).roundToInt()
    val explanation = when {
        !motor.powered -> "The motor is switched off. Start it again to explore how PWM and supply voltage affect speed."
        duty == 0 -> "At 0% duty cycle, the driver never applies power. The motor is stopped."
        else -> "At $duty% duty cycle, the output is on for $duty% of each PWM period. The ideal average voltage is ${f1(averageVoltage)} V, giving an estimated ${thousands(rpm)} RPM in this simplified model."
    }

    ToolCard("Control a DC motor", "Use PWM to change the average power delivered to a motor.") {
        StatusBadge(if (rpm > 0) "RUNNING" else "STOPPED")
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { MotorRotor(rpm) }
        Text("DC MOTOR · PWM DRIVE", color = Brand.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
        MetricRow(
            listOf(
                "Duty cycle" to "${if (motor.powered) duty else 0} %",
                "Estimated speed" to "${thousands(rpm)} RPM",
                "Average voltage" to "${f1(averageVoltage)} V"
            )
        )
        LabSlider("PWM duty cycle", "$duty%", motor.duty, 0f..100f, 1f) { motor.duty = it; explore("motor") }
        LabSlider("Supply voltage", "$supply V", motor.supply, 3f..24f, 1f) { motor.supply = it; explore("motor") }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { motor.powered = !motor.powered; explore("motor") }) {
                Text(if (motor.powered) "Stop motor" else "Start motor")
            }
            TextButton(onClick = { motor.reset(); explore("motor") }) { Text("Reset") }
        }
        HintText("Idealised no-load motor model. Rotor animation speed is scaled so it stays visible.")
        LearningNote(explanation, "speed is estimated as proportional to average voltage. Real motors also depend on load, torque, friction and driver losses.")
    }
}

@Composable
private fun MotorRotor(rpm: Int) {
    var angle by remember { mutableStateOf(0f) }
    val currentRpm by rememberUpdatedState(rpm)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = (now - last) / 1_000_000_000f
                    val degPerSec = (currentRpm / 6000f).coerceIn(0f, 1f) * 720f
                    angle = (angle + degPerSec * dt) % 360f
                }
                last = now
            }
        }
    }
    Canvas(Modifier.size(150.dp)) {
        val c = center
        val r = size.minDimension / 2f
        drawCircle(ToolPale, r, c)
        drawCircle(ToolTeal, r - 3f, c, style = Stroke(6f))
        rotate(angle, c) {
            for (i in 0 until 4) {
                rotate(i * 90f, c) {
                    drawRoundRect(
                        ToolTeal,
                        topLeft = Offset(c.x - r * 0.09f, c.y - r * 0.78f),
                        size = Size(r * 0.18f, r * 0.7f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
        }
        drawCircle(ToolInk, r * 0.14f, c)
    }
}

// ---------- experiment 3: ultrasonic sensor ----------

@Composable
private fun SensorPanel(sensor: SensorState, explore: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val distance = sensor.distance.roundToInt()
    val echoUs = (distance * 20000f / 343f).roundToInt()
    val status = when {
        sensor.phase == 1 -> "TRANSMITTING…"
        sensor.phase == 2 -> "ECHO RECEIVED"
        distance > 350 -> "NEAR MAX RANGE"
        else -> "READY"
    }
    val feedback = when (sensor.phase) {
        1 -> "Pulse sent. Waiting for the echo to return…"
        2 -> "Echo received in ${thousands(echoUs)} µs. Calculated distance: $distance cm."
        else -> "Ready to measure. Send an ultrasonic pulse."
    }

    ToolCard("Measure distance with sound", "See how an ultrasonic sensor measures the time taken by an echo.") {
        StatusBadge(status)
        SensorScene(distance, sensor.phase == 1)
        MetricRow(
            listOf(
                "Measured distance" to "${f1(distance.toFloat())} cm",
                "Echo time" to "${thousands(echoUs)} µs",
                "Sound speed" to "343 m/s"
            )
        )
        LabSlider("Object distance", "$distance cm", sensor.distance, 2f..400f, 1f) {
            sensor.job?.cancel()
            sensor.distance = it
            sensor.phase = 0
            explore("sensor")
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = sensor.phase != 1,
                onClick = {
                    explore("sensor")
                    sensor.job?.cancel()
                    sensor.phase = 1
                    val wait = (echoUs / 1000L).coerceIn(120L, 900L)
                    sensor.job = scope.launch {
                        delay(wait)
                        sensor.phase = 2
                    }
                }
            ) { Text(if (sensor.phase == 1) "Listening…" else "Send pulse") }
            TextButton(onClick = {
                sensor.job?.cancel()
                sensor.distance = 30f
                sensor.phase = 0
                explore("sensor")
            }) { Text("Reset") }
        }
        HintText("Typical HC-SR04 range: 2–400 cm")
        HintText(feedback)
        LearningNote(
            "Distance = (echo time × speed of sound) ÷ 2. The division by two accounts for the sound travelling to the object and back again.",
            "assumes a sound speed of 343 m/s at approximately 20°C and a clean echo."
        )
    }
}

@Composable
private fun SensorScene(distance: Int, transmitting: Boolean) {
    Canvas(Modifier.fillMaxWidth().paper().aspectRatio(620f / 235f)) {
        val s = size.width / 620f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)

        // sensor board
        drawRoundRect(ToolInk, o(35f, 70f), Size(105f * s, 92f * s), CornerRadius(13f * s))
        for (cx in listOf(72f, 111f)) {
            drawCircle(Color(0xFFCBD5D1), 24f * s, o(cx, 111f))
            drawCircle(Color(0xFF3B4B48), 15f * s, o(cx, 111f))
        }
        label("HC-SR04", 87f * s, 184f * s, 11f * s)

        // sound waves
        val waveAlpha = if (transmitting) 0.95f else 0.45f
        val waveStroke = Stroke(3f * s, cap = StrokeCap.Round)
        val outer = Path().apply {
            moveTo(145f * s, 75f * s); quadraticBezierTo(235f * s, 8f * s, 325f * s, 75f * s)
            moveTo(145f * s, 150f * s); quadraticBezierTo(235f * s, 217f * s, 325f * s, 150f * s)
        }
        val inner = Path().apply {
            moveTo(145f * s, 91f * s); quadraticBezierTo(220f * s, 42f * s, 290f * s, 91f * s)
            moveTo(145f * s, 135f * s); quadraticBezierTo(220f * s, 184f * s, 290f * s, 135f * s)
        }
        drawPath(outer, ToolTeal, alpha = waveAlpha * 0.7f, style = waveStroke)
        drawPath(inner, ToolTeal, alpha = waveAlpha, style = waveStroke)

        // distance line
        val x = 165f + (distance - 2f) / 398f * 350f
        drawLine(
            WireGrey, o(150f, 111f), o(520f, 111f), strokeWidth = 2f * s,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * s, 8f * s))
        )
        label("$distance cm", (150f + x) / 2f * s, 99f * s, 13f * s, ToolInk)

        // object
        drawRoundRect(Color(0xFF334155), o(x - 12f, 48f), Size(24f * s, 126f * s), CornerRadius(5f * s))
        drawLine(Color(0xFF334155), o(x - 19f, 43f), o(x + 19f, 43f), strokeWidth = 4f * s, cap = StrokeCap.Round)
        label("OBJECT", x * s, 202f * s, 11f * s)
    }
}

// ---------- knowledge check ----------

@Composable
private fun ChallengeCard() {
    var answered by remember { mutableStateOf<Int?>(null) }
    val options = listOf("100 Ω", "300 Ω", "1,000 Ω")
    val correctIndex = 1

    ToolCard(
        "Quick engineering challenge",
        "A 5 V supply powers a red LED with a 2 V forward drop. Which resistor gives approximately 10 mA of current?"
    ) {
        options.forEachIndexed { i, text ->
            val bg = when {
                answered == null -> Brand.canvas
                i == correctIndex -> Brand.correct
                i == answered -> Brand.wrong
                else -> Brand.canvas
            }
            Card(
                modifier = Modifier.fillMaxWidth().clickable(enabled = answered == null) { answered = i },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = bg)
            ) {
                Text(text, color = Brand.ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(14.dp))
            }
        }
        HintText(
            when (answered) {
                null -> "Choose an answer to test your understanding."
                correctIndex -> "Correct! R = (5 V − 2 V) ÷ 0.01 A = 300 Ω. Great engineering!"
                else -> "Not quite. Use Ohm’s law: R = (5 − 2) ÷ 0.01. That gives 300 Ω. Try the LED experiment to see why."
            }
        )
    }
}
