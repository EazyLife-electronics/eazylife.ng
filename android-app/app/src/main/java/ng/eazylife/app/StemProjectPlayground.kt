package ng.eazylife.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private data class ArduinoProject(
    val number: Int,
    val title: String,
    val category: String,
    val slug: String,
    val native: Boolean
)

private val arduinoProjects = listOf(
    ArduinoProject(1, "Motion-activated security light", "Sensors & alarms", "pir-project", true),
    ArduinoProject(2, "Digital read & digital write", "Arduino basics", "digital-project", true),
    ArduinoProject(3, "Potentiometer to LED dimmer", "Arduino basics", "analog-project", true),
    ArduinoProject(4, "Flame detection alarm", "Sensors & alarms", "fire-project", true),
    ArduinoProject(5, "Gas & smoke leak alarm", "Sensors & alarms", "mq2-project", true),
    ArduinoProject(6, "Automatic tank filling pump", "Automation", "pump-project", false),
    ArduinoProject(7, "Sensor-controlled smart valve", "Automation", "valve-project", false),
    ArduinoProject(8, "Weather station with 16×2 LCD", "Displays", "dht-project", false),
    ArduinoProject(9, "Automatic night light", "Sensors & alarms", "ldr-project", false),
    ArduinoProject(10, "Traffic light controller", "Automation", "traffic-project", false),
    ArduinoProject(11, "Automatic door opener", "Automation", "servo-project", false),
    ArduinoProject(12, "Water tank overflow alarm", "Automation", "tank-alarm-project", false),
    ArduinoProject(13, "Ultrasonic servo radar", "Robotics", "radar-project", false),
    ArduinoProject(14, "Ultrasonic parking assistant", "Robotics", "parking-project", false),
    ArduinoProject(15, "Temperature-controlled fan", "Control systems", "fan-project", false),
    ArduinoProject(16, "Two-sensor line follower", "Robotics", "line-project", false),
    ArduinoProject(17, "Stepper motor positioning", "Robotics", "stepper-project", false),
    ArduinoProject(18, "Infrared remote control", "Arduino basics", "ir-project", false),
    ArduinoProject(19, "Battery voltage monitor", "Sensors & alarms", "battery-project", false),
    ArduinoProject(20, "Wheel encoder speed counter", "Robotics", "encoder-project", false)
)

@Composable
internal fun StemProjectPlaygroundScreen(
    padding: androidx.compose.foundation.layout.PaddingValues,
    onBack: () -> Unit,
    onOpenLegacy: (String) -> Unit
) {
    var selected by remember { mutableIntStateOf(0) }
    if (selected in 1..5) {
        when (selected) {
            1 -> PirMotionSimulation(padding, { selected = 0 })
            2 -> DigitalIoSimulation(padding, { selected = 0 })
            3 -> PotentiometerSimulation(padding, { selected = 0 })
            4 -> FlameAlarmSimulation(padding, { selected = 0 })
            5 -> GasAlarmSimulation(padding, { selected = 0 })
        }
        return
    }

    ToolScaffold(
        padding = padding,
        title = "Arduino Project Playground",
        subtitle = "20 guided project models. Change an input, watch the visual response and connect it to the Arduino logic.",
        backLabel = "STEM learning",
        onBack = onBack
    ) {
        ToolCard("Your virtual workbench", "The first five projects are now native Android simulations. The remaining projects open their existing interactive model while they are converted.") {
            Text("CHOOSE A PROJECT", color = ToolTeal, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            arduinoProjects.forEach { project ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    colors = CardDefaults.cardColors(containerColor = ToolPale),
                    onClick = {
                        if (project.native) selected = project.number
                        else onOpenLegacy("https://eazylife.ng/stem-projects.html#${project.slug}")
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).background(Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(project.number.toString().padStart(2, '0'), color = ToolTeal, fontWeight = FontWeight.ExtraBold)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(project.title, color = ToolInk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(project.category, color = ToolMuted, fontSize = 10.sp)
                        }
                        Text(if (project.native) "NATIVE  ›" else "OPEN  ›", color = ToolTeal, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }
            }
        }
        HintText("These are simplified educational models, not exact hardware emulators or safety-certified systems. Use suitable low-voltage hardware and verify component ratings before building.")
    }
}

@Composable
private fun SimulationScaffold(
    padding: androidx.compose.foundation.layout.PaddingValues,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    ToolScaffold(padding, title, subtitle, "Project playground", onBack) { content() }
}

@Composable
private fun ScenePanel(title: String, status: String, content: @Composable () -> Unit) {
    ToolCard(title, status) {
        Box(
            modifier = Modifier.fillMaxWidth().background(Color(0xFFEDF5F2), RoundedCornerShape(15.dp)).padding(14.dp),
            contentAlignment = Alignment.Center
        ) { content() }
    }
}

@Composable
private fun SceneNode(label: String, symbol: String, active: Boolean = false) {
    Column(
        modifier = Modifier.background(if (active) Color(0xFFD6F4E7) else Color.White, RoundedCornerShape(12.dp)).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(symbol, fontSize = 26.sp)
        Text(label, color = ToolInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(if (active) "ACTIVE" else "IDLE", color = if (active) ToolTeal else ToolMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SceneArrow() {
    Text("→", color = ToolTeal, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
}

@Composable
private fun StateLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = ToolMuted, fontSize = 12.sp)
        Text(value, color = ToolInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun PirMotionSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var hold by remember { mutableIntStateOf(5) }
    var active by remember { mutableStateOf(false) }
    var movement by remember { mutableIntStateOf(0) }
    LaunchedEffect(active, movement, hold) {
        if (active) {
            delay(hold * 1000L)
            active = false
        }
    }
    SimulationScaffold(padding, "01 · Motion-activated security light", "A PIR sensor detects a change in infrared energy. Its digital output triggers the light and buzzer.", onBack) {
        ScenePanel("ROOM SIMULATION", if (active) "MOTION DETECTED · OUTPUT HIGH" else "AREA CLEAR · SENSOR IDLE") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                SceneNode("PERSON", "🚶", active)
                SceneArrow()
                SceneNode("PIR SENSOR", "◉", active)
                SceneArrow()
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (active) "💡" else "⚫", fontSize = 27.sp)
                    Text("LAMP", color = ToolInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(if (active) "ON" else "OFF", color = ToolTeal, fontSize = 9.sp)
                    Spacer(Modifier.height(7.dp))
                    Text(if (active) "🔔 ON" else "🔕 OFF", fontSize = 12.sp)
                }
            }
        }
        ToolCard("Try the sensor") {
            StateLine("PIR output", if (active) "HIGH · MOTION" else "LOW · NO MOTION")
            StateLine("LED / buzzer", if (active) "ON" else "OFF")
            StateLine("Hold time", "$hold seconds")
            Text("Output hold time", color = ToolInk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Slider(hold.toFloat(), { hold = it.roundToInt().coerceIn(2, 15) }, valueRange = 2f..15f)
            Button(onClick = { movement++; active = true }, modifier = Modifier.fillMaxWidth()) { Text("Make person move") }
            TextButton(onClick = { active = false; hold = 5 }) { Text("Reset simulation") }
            HintText("Each movement retriggers the simplified hold timer. Real PIR modules detect changes in infrared energy; they do not identify a person.")
        }
        ToolCard("Arduino logic") {
            Text("if (motionDetected) { digitalWrite(LED, HIGH); digitalWrite(BUZZER, HIGH); } else { digitalWrite(LED, LOW); digitalWrite(BUZZER, LOW); }", color = ToolInk, fontSize = 11.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun DigitalIoSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    SimulationScaffold(padding, "02 · Digital read & digital write", "A push button is read on a digital input. The Arduino copies that logic state to an LED output.", onBack) {
        ScenePanel("ARDUINO INPUT / OUTPUT", if (pressed) "INPUT HIGH · OUTPUT HIGH" else "INPUT LOW · OUTPUT LOW") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                SceneNode("D2 INPUT", if (pressed) "🟢" else "⚪", pressed)
                SceneArrow()
                SceneNode("ARDUINO", "▦", pressed)
                SceneArrow()
                SceneNode("D13 LED", if (pressed) "💡" else "⚫", pressed)
            }
        }
        ToolCard("Press the virtual button") {
            StateLine("Button", if (pressed) "PRESSED" else "RELEASED")
            StateLine("digitalRead(D2)", if (pressed) "HIGH · 1" else "LOW · 0")
            StateLine("digitalWrite(D13)", if (pressed) "HIGH · 1" else "LOW · 0")
            StateLine("LED", if (pressed) "ON" else "OFF")
            Button(onClick = { pressed = true }, modifier = Modifier.fillMaxWidth()) { Text("Press and hold button") }
            TextButton(onClick = { pressed = false }) { Text("Release button / reset") }
            HintText("This model assumes an external pull-down arrangement: pressed = HIGH, released = LOW. An INPUT_PULLUP circuit uses the opposite logic.")
        }
        ToolCard("Arduino logic") { Text("int buttonState = digitalRead(2);\ndigitalWrite(13, buttonState);", color = ToolInk, fontSize = 12.sp) }
    }
}

@Composable
private fun PotentiometerSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var position by remember { mutableIntStateOf(50) }
    val raw = (position * 1023f / 100f).roundToInt()
    val pwm = (raw * 255f / 1023f).roundToInt()
    SimulationScaffold(padding, "03 · Potentiometer to LED dimmer", "A variable voltage is converted by the ADC, then mapped to a PWM output that controls LED brightness.", onBack) {
        ScenePanel("LIVE ANALOG-TO-PWM MODEL", "Turn the potentiometer and watch the LED respond") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                SceneNode("10 kΩ POT", "🎛️")
                SceneArrow()
                SceneNode("ANALOG A0", "▥")
                SceneArrow()
                SceneNode("PWM LED", if (position > 0) "💡" else "⚫", position > 0)
            }
            Box(Modifier.fillMaxWidth().padding(top = 12.dp).height(12.dp).background(Color(0xFFD4E1DC), RoundedCornerShape(8.dp))) {
                Box(Modifier.fillMaxWidth(position / 100f).height(12.dp).background(Color(0xFFF2B84B), RoundedCornerShape(8.dp)))
            }
            Text("LED brightness · $position%", color = ToolInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        ToolCard("Adjust the potentiometer") {
            Text("Position · $position%", color = ToolInk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Slider(position.toFloat(), { position = it.roundToInt() }, valueRange = 0f..100f)
            StateLine("analogRead(A0)", "$raw / 1023")
            StateLine("analogWrite(PWM)", "$pwm / 255")
            StateLine("LED brightness", "$position%")
            TextButton(onClick = { position = 50 }) { Text("Reset to 50%") }
            HintText("On an Arduino Uno, analogRead() is 10-bit (0–1023). analogWrite() uses an 8-bit PWM value (0–255) on supported pins.")
        }
        ToolCard("Arduino logic") { Text("int sensor = analogRead(A0);\nint brightness = map(sensor, 0, 1023, 0, 255);\nanalogWrite(9, brightness);", color = ToolInk, fontSize = 12.sp) }
    }
}

@Composable
private fun FlameAlarmSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var intensity by remember { mutableIntStateOf(0) }
    val alarm = intensity >= 45
    SimulationScaffold(padding, "04 · Flame detection alarm", "A flame sensor provides an infrared signal. The Arduino compares it with an example threshold and activates an alarm output.", onBack) {
        ScenePanel("FLAME SENSOR MONITOR", if (alarm) "FLAME SIGNAL DETECTED · ALARM" else "NO FLAME DETECTED") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                SceneNode("IR SOURCE", if (intensity > 0) "🔥" else "⚫", intensity > 0)
                SceneArrow()
                SceneNode("SENSOR", "◉", alarm)
                SceneArrow()
                SceneNode("BUZZER", if (alarm) "🔔" else "🔕", alarm)
            }
            Text("Signal intensity · $intensity%", color = ToolInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Box(Modifier.fillMaxWidth().height(10.dp).background(Color(0xFFD4E1DC), RoundedCornerShape(8.dp))) {
                Box(Modifier.fillMaxWidth(intensity / 100f).height(10.dp).background(if (alarm) Color(0xFFD9534F) else Color(0xFFE8A83E), RoundedCornerShape(8.dp)))
            }
        }
        ToolCard("Change infrared intensity") {
            Slider(intensity.toFloat(), { intensity = it.roundToInt() }, valueRange = 0f..100f)
            StateLine("Sensor output", if (alarm) "HIGH · FLAME SIGNAL" else "LOW · CLEAR")
            StateLine("Alarm output", if (alarm) "ON · ALERT" else "OFF")
            StateLine("Example threshold", "45%")
            TextButton(onClick = { intensity = 0 }) { Text("Reset simulation") }
            HintText("Learning model only. Real fire detection requires certified smoke/heat systems and correct installation. Never test a sensor with an open flame.")
        }
        ToolCard("Arduino logic") { Text("if (flameSignal >= threshold) {\n  digitalWrite(BUZZER, HIGH);\n} else {\n  digitalWrite(BUZZER, LOW);\n}", color = ToolInk, fontSize = 12.sp) }
    }
}

@Composable
private fun GasAlarmSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var gas by remember { mutableIntStateOf(100) }
    var threshold by remember { mutableIntStateOf(600) }
    val adc = ((gas - 100) * 1023f / 1900f).roundToInt()
    val alarm = gas >= threshold
    val gauge = ((gas - 100) / 1900f).coerceIn(0.03f, 1f)
    SimulationScaffold(padding, "05 · Gas & smoke leak alarm", "Explore an MQ-2 sensor model, an adjustable threshold and the buzzer response.", onBack) {
        ScenePanel("MQ-2 GAS SENSOR", if (alarm) "GAS LEVEL ABOVE SETPOINT" else "AIR QUALITY NORMAL") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                SceneNode("GAS LEVEL", "☁️", gas > 350)
                SceneArrow()
                SceneNode("MQ-2", "▤", alarm)
                SceneArrow()
                SceneNode("BUZZER", if (alarm) "🔔" else "🔕", alarm)
            }
            Box(Modifier.fillMaxWidth().height(12.dp).background(Color(0xFFD4E1DC), RoundedCornerShape(8.dp))) {
                Box(Modifier.fillMaxWidth(gauge).height(12.dp).background(if (alarm) Color(0xFFD9534F) else Color(0xFF55AA76), RoundedCornerShape(8.dp)))
            }
            Text(if (alarm) "ALERT" else if (gas > 350) "ELEVATED" else "LOW", color = if (alarm) Color(0xFFD9534F) else ToolTeal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        ToolCard("Adjust the simulated readings") {
            Text("Gas concentration · $gas ppm (illustrative)", color = ToolInk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Slider(gas.toFloat(), { gas = it.roundToInt().coerceIn(100, 2000) }, valueRange = 100f..2000f)
            Text("Alarm threshold · $threshold ppm", color = ToolInk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Slider(threshold.toFloat(), { threshold = (it / 50f).roundToInt() * 50 }, valueRange = 300f..1500f)
            StateLine("Illustrative ADC", "$adc / 1023")
            StateLine("Buzzer", if (alarm) "ON · ALERT" else "OFF")
            TextButton(onClick = { gas = 100; threshold = 600 }) { Text("Reset simulation") }
            HintText("MQ-2 sensors need warm-up and calibration. These ppm values are illustrative, not calibrated measurements. Do not use this model or an uncalibrated MQ-2 as a life-safety detector.")
        }
        ToolCard("Arduino logic") { Text("int reading = analogRead(A0);\nif (reading >= alarmThreshold) {\n  digitalWrite(BUZZER, HIGH);\n}", color = ToolInk, fontSize = 12.sp) }
    }
}
