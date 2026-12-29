package ng.eazylife.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

/* Module 01: Potentiometer to LED. Native port of stem-potentiometer-led.html (lesson + experiment). */

private val potLessonCode = """const int potPin = A0;
const int ledPin = 9;

void setup() {
  pinMode(ledPin, OUTPUT);
  Serial.begin(9600);
}

void loop() {
  int sensorValue = analogRead(potPin);       // 0 to 1023
  int brightness = map(sensorValue, 0, 1023, 0, 255);

  analogWrite(ledPin, brightness);            // PWM output
  Serial.print("ADC: ");
  Serial.print(sensorValue);
  Serial.print("  PWM: ");
  Serial.println(brightness);

  delay(20);
}"""

private val potentiometerLesson = NativeLessonContent(
    moduleLabel = "MODULE 01",
    title = "Potentiometer to LED",
    timeText = "About 30–45 minutes",
    learnHeading = "How does the circuit work?",
    learnIntro = "Follow the signal from your hand to the LED.",
    concepts = listOf(
        LessonConcept(
            "The potentiometer is a variable voltage divider",
            listOf(
                "A potentiometer has three terminals. The two outer terminals connect across a supply. The middle terminal, called the wiper, provides a voltage that changes as the knob turns.",
                "With a 10 kΩ potentiometer connected across 5 V, the wiper can produce a voltage from approximately 0 V to 5 V."
            )
        ),
        LessonConcept(
            "The microcontroller measures the voltage",
            listOf(
                "An Arduino Uno's 10-bit analogue-to-digital converter (ADC) represents the input as a number from 0 to 1023 when using the default 5 V reference.",
                "Zero represents approximately 0 V; 1023 represents a voltage close to the reference voltage. The reading is a digital representation, not a direct measurement in volts."
            )
        ),
        LessonConcept(
            "PWM controls the LED's average power",
            listOf(
                "The Arduino Uno does not produce a continuously variable analogue voltage on its PWM pins. Instead, it switches the output rapidly between LOW and HIGH. Changing the fraction of time spent HIGH changes the duty cycle and the LED's apparent brightness.",
                "On an Uno, analogWrite() uses values from 0 to 255. Pin 9 supports PWM."
            )
        )
    ),
    callout = "Key distinction: the potentiometer produces a variable voltage, the ADC measures it, and PWM switches the LED output rapidly. These are three related but different operations.",
    glossary = listOf(
        LessonTerm("Voltage divider", "A circuit that provides a fraction of an input voltage."),
        LessonTerm("Wiper", "The moving middle contact of a potentiometer."),
        LessonTerm("ADC", "Analogue-to-digital converter, turns an analogue input into a number."),
        LessonTerm("PWM", "Pulse-width modulation, controls average output by changing ON time."),
        LessonTerm("Duty cycle", "The percentage of each PWM cycle that the output is HIGH.")
    ),
    experimentHeading = "Turn the virtual potentiometer",
    experimentIntro = "Move the slider and follow the input voltage, ADC reading and PWM output.",
    modelCaveat = "This is a simplified behavioural model of the signal relationship. It does not emulate Arduino electrical characteristics, ADC noise, PWM frequency, LED current or component tolerances. Your physical circuit may produce slightly different readings and brightness.",
    experimentPrompts = listOf(
        "Set the potentiometer to 0%. What are the voltage, ADC and PWM readings?",
        "Move it to about 25%. Are the ADC and PWM values also about one quarter of their maximum?",
        "Try 100%. What happens to the LED in the model?",
        "Why does the Arduino use a value from 0–1023 for the input but 0–255 for the PWM command?"
    ),
    buildHeading = "Build the real circuit",
    buildIntro = "Use an Arduino Uno, a potentiometer and one LED to reproduce the experiment.",
    components = listOf(
        "Arduino Uno or compatible 5 V board",
        "10 kΩ potentiometer",
        "One standard indicator LED",
        "220 Ω to 330 Ω resistor",
        "Breadboard and jumper wires",
        "USB cable and computer with Arduino IDE"
    ),
    safetyNote = "Before powering: include the series resistor with the LED. Never connect an LED directly between an Arduino output pin and GND. Keep the circuit to the board's low-voltage supply; disconnect USB power before changing wiring.",
    wiring = listOf(
        LessonWire("Potentiometer outer terminal 1", "5 V"),
        LessonWire("Potentiometer outer terminal 2", "GND"),
        LessonWire("Potentiometer middle terminal (wiper)", "A0"),
        LessonWire("Arduino pin 9 (PWM)", "LED anode (+), through 220–330 Ω resistor"),
        LessonWire("LED cathode (−)", "GND")
    ),
    wiringNote = "If the potentiometer turns in the opposite direction from what you expect, swap its two outer connections. The wiper remains connected to A0.",
    code = potLessonCode,
    codeNote = "Upload the sketch, open Serial Monitor at 9600 baud and turn the potentiometer.",
    observations = listOf(
        "Turning the potentiometer changes the voltage at A0.",
        "The ADC reading changes between approximately 0 and 1023.",
        "The PWM command changes between 0 and 255.",
        "The LED becomes brighter or dimmer as the PWM duty cycle changes."
    ),
    troubleshooting = listOf(
        LessonTrouble("ADC value does not change", "Check that the potentiometer's wiper is connected to A0, the outer terminals go to 5 V and GND, and all ground connections are common."),
        LessonTrouble("LED stays off", "Check LED polarity, the D9 connection, the resistor path to GND, and that the sketch is uploaded to the correct board and port."),
        LessonTrouble("LED is always fully bright", "Check whether the wiper is accidentally connected to 5 V, or whether the code reads a different analogue pin from the one wired."),
        LessonTrouble("Brightness changes in reverse", "Swap the potentiometer's two outer terminals. Keep the middle wiper terminal connected to A0.")
    ),
    quiz = LessonQuiz(
        heading = "Why are there two different number ranges?",
        intro = "The Arduino Uno reads an analogue input as a 10-bit value, then sends an 8-bit PWM command.",
        prompt = "Which statement is correct?",
        options = listOf(
            "The ADC and PWM are both 10-bit values.",
            "The ADC reading is 0–1023, while analogWrite uses 0–255 on Uno PWM pins.",
            "PWM creates a true, continuously variable analogue voltage on pin 9."
        ),
        correctIndex = 1,
        correctFeedback = "Correct. The ADC is 10-bit (0–1023) and Uno PWM uses 8 bits (0–255), so the program maps one range to the other.",
        wrongFeedback = "Not quite. The ADC reading is 0–1023, while analogWrite uses 0–255 on Uno PWM pins."
    )
)

@Composable
fun PotentiometerLedLessonScreen(padding: PaddingValues, onBack: () -> Unit) {
    NativeLessonScreen(
        padding = padding,
        content = potentiometerLesson,
        onBack = onBack,
        backLabel = "Lesson library"
    ) { PotentiometerExperiment() }
}

@Composable
private fun ColumnScope.PotentiometerExperiment() {
    var position by remember { mutableStateOf(50f) }
    val pos = position.roundToInt()
    val voltage = pos / 100f * 5f
    val adc = (pos / 100f * 1023f).roundToInt()
    val pwm = floor(adc * 255f / 1023f).toInt()
    val brightness = pwm / 255f * 100f

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Potentiometer position", color = Brand.ink, fontSize = 13.sp)
        Text("$pos%", color = Brand.teal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
    Slider(value = position, onValueChange = { position = it.roundToInt().toFloat() }, valueRange = 0f..100f)
    Text("Circuit schematic · Arduino Uno", color = Brand.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    PotentiometerLedSchematic(pos / 100f)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        HintText("0% · GND")
        HintText("100% · 5 V")
    }
    PotTrack(pos / 100f)
    HintText("10 kΩ potentiometer · wiper output")

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ResultTile("Wiper voltage", String.format(Locale.US, "%.2f V", voltage), Modifier.weight(1f))
        ResultTile("ADC reading", "$adc / 1023", Modifier.weight(1f))
        ResultTile("PWM command", "$pwm / 255", Modifier.weight(1f))
    }

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { LedBulb(brightness / 100f) }
    Text("LED · D9", color = Brand.muted, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("LED brightness (model)", color = Brand.ink, fontSize = 13.sp)
        Text("${brightness.roundToInt()}%", color = Brand.teal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
    Box(Modifier.fillMaxWidth().height(8.dp).background(Brand.pale, RoundedCornerShape(4.dp))) {
        Box(Modifier.fillMaxWidth(brightness / 100f).height(8.dp).background(ToolTeal, RoundedCornerShape(4.dp)))
    }
    HintText(
        "At $pos% potentiometer position, the wiper voltage is approximately ${String.format(Locale.US, "%.2f", voltage)} V. " +
            "The 10-bit ADC produces $adc and the mapped 8-bit PWM command is $pwm."
    )
    TextButton(onClick = { position = 50f }) { Text("Reset experiment") }
}

@Composable
private fun PotentiometerLedSchematic(fraction: Float) {
    Canvas(
        Modifier.fillMaxWidth().paper()
            .aspectRatio(620f / 250f)
            .background(Color(0xFFF7FAF9), RoundedCornerShape(14.dp))
    ) {
        val s = size.width / 620f
        val ink = ToolInk
        val wire = Color(0xFF6B8580)
        val signal = ToolTeal
        val active = Color(0xFFF59E0B)
        val sw = 3.5f * s
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = wire, width: Float = sw) {
            drawLine(color, p(x1, y1), p(x2, y2), strokeWidth = width, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        fun label(value: String, x: Float, y: Float, px: Float = 11f, color: Color = ink) {
            val paint = Paint().apply {
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
                textSize = px * s
                this.color = color.toArgb()
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            drawContext.canvas.nativeCanvas.drawText(value, x * s, y * s, paint)
        }

        // Potentiometer outer terminals and resistive track.
        drawRoundRect(Color.White, p(35f, 82f), Size(190f * s, 76f * s), CornerRadius(12f * s))
        drawRoundRect(signal, p(35f, 82f), Size(190f * s, 76f * s), CornerRadius(12f * s), style = Stroke(2f * s))
        val zig = Path().apply {
            moveTo(70f * s, 120f * s)
            lineTo(82f * s, 108f * s); lineTo(94f * s, 132f * s)
            lineTo(106f * s, 108f * s); lineTo(118f * s, 132f * s)
            lineTo(130f * s, 108f * s); lineTo(142f * s, 132f * s)
            lineTo(154f * s, 108f * s); lineTo(166f * s, 120f * s)
        }
        drawPath(zig, ink, style = Stroke(2.5f * s))
        line(35f, 120f, 70f, 120f)
        line(166f, 120f, 225f, 120f)
        val wiperX = 70f + 96f * fraction
        line(wiperX, 120f, wiperX, 48f, active, 3f * s)
        line(wiperX, 48f, 260f, 48f, active, 3f * s)
        line(260f, 48f, 260f, 140f, active, 3f * s)
        line(260f, 140f, 280f, 140f, active, 3f * s)
        drawCircle(active, 5f * s, p(wiperX, 120f))
        label("10 kΩ POT", 130f, 101f, 11f)
        label("5 V", 35f, 72f, 10f, signal)
        label("GND", 225f, 143f, 10f)
        label("WIPER → A0", 260f, 34f, 10f, active)

        // 5 V supply rail to the potentiometer.
        line(35f, 120f, 20f, 120f)
        line(20f, 120f, 20f, 24f)
        line(20f, 24f, 350f, 24f)
        line(350f, 24f, 350f, 78f)
        label("5 V", 145f, 17f, 10f, signal)

        // Arduino controller.
        drawRoundRect(Color(0xFFE4F3EF), p(280f, 78f), Size(145f * s, 112f * s), CornerRadius(12f * s))
        drawRoundRect(signal, p(280f, 78f), Size(145f * s, 112f * s), CornerRadius(12f * s), style = Stroke(2.5f * s))
        label("ARDUINO UNO", 352f, 105f, 12f)
        label("5V  SUPPLY", 352f, 127f, 10f, signal)
        label("A0  INPUT", 352f, 149f, 10f, active)
        label("D9  PWM", 352f, 173f, 10f, signal)

        // PWM output, current-limiting resistor and LED.
        line(425f, 166f, 455f, 166f, active)
        val resistor = Path().apply {
            moveTo(455f * s, 166f * s)
            lineTo(465f * s, 155f * s); lineTo(477f * s, 177f * s)
            lineTo(489f * s, 155f * s); lineTo(501f * s, 177f * s)
            lineTo(513f * s, 155f * s); lineTo(525f * s, 166f * s)
        }
        drawPath(resistor, ink, style = Stroke(2.5f * s))
        line(525f, 166f, 548f, 166f, active)
        drawCircle(Color(0xFFFFD166).copy(alpha = 0.15f + fraction * 0.65f), (17f + fraction * 10f) * s, p(565f, 166f))
        drawCircle(if (fraction > 0.02f) Color(0xFFFACC15) else Color(0xFF647873), 12f * s, p(565f, 166f))
        line(577f, 166f, 590f, 166f)
        line(590f, 166f, 590f, 215f)
        line(590f, 215f, 225f, 215f)
        line(225f, 120f, 225f, 215f)
        line(390f, 190f, 390f, 215f)
        line(225f, 215f, 590f, 215f)
        label("220–330 Ω", 490f, 145f, 10f)
        label("LED", 565f, 194f, 10f)
        label("COMMON GND", 410f, 237f, 10f)
        label("PWM brightness follows the wiper position", 365f, 80f, 10f, signal)
    }
}

@Composable
private fun PotTrack(fraction: Float) {
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().paper().height(28.dp)) {
        val r = 11.dp.toPx()
        val y = size.height / 2f
        drawLine(Color(0xFFCFE3DE), Offset(r, y), Offset(size.width - r, y), strokeWidth = 8.dp.toPx(), cap = StrokeCap.Round)
        val x = r + (size.width - 2 * r) * fraction
        drawLine(ToolTeal, Offset(r, y), Offset(x, y), strokeWidth = 8.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(Color.White, r, Offset(x, y))
        drawCircle(ToolTeal, r, Offset(x, y), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
    }
}

@Composable
private fun LedBulb(b: Float) {
    Canvas(Modifier.size(120.dp)) {
        val c = center
        val glowR = size.minDimension / 2f * (0.55f + b * 0.8f).coerceAtMost(1f)
        drawCircle(Color(0xFFFACC15).copy(alpha = (0.04f + b * 0.72f) * 0.8f), glowR, c)
        drawCircle(Color(0xFFFACC15).copy(alpha = 0.28f + b * 0.72f), 22.dp.toPx(), c)
        drawCircle(Color(0x33000000), 22.dp.toPx(), c, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
    }
}
