package ng.eazylife.app

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.rotate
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
    ArduinoProject(6, "Automatic tank filling pump", "Automation", "pump-project", true),
    ArduinoProject(7, "Sensor-controlled smart valve", "Automation", "valve-project", true),
    ArduinoProject(8, "Weather station with 16×2 LCD", "Displays", "dht-project", true),
    ArduinoProject(9, "Automatic night light", "Sensors & alarms", "ldr-project", true),
    ArduinoProject(10, "Traffic light controller", "Automation", "traffic-project", true),
    ArduinoProject(11, "Automatic door opener", "Automation", "servo-project", true),
    ArduinoProject(12, "Water tank overflow alarm", "Automation", "tank-alarm-project", true),
    ArduinoProject(13, "Ultrasonic servo radar", "Robotics", "radar-project", true),
    ArduinoProject(14, "Ultrasonic parking assistant", "Robotics", "parking-project", true),
    ArduinoProject(15, "Temperature-controlled fan", "Control systems", "fan-project", true),
    ArduinoProject(16, "Two-sensor line follower", "Robotics", "line-project", true),
    ArduinoProject(17, "Stepper motor positioning", "Robotics", "stepper-project", true),
    ArduinoProject(18, "Infrared remote control", "Arduino basics", "ir-project", true),
    ArduinoProject(19, "Battery voltage monitor", "Sensors & alarms", "battery-project", true),
    ArduinoProject(20, "Wheel encoder speed counter", "Robotics", "encoder-project", true)
)

@Composable
internal fun StemProjectPlaygroundScreen(
    padding: androidx.compose.foundation.layout.PaddingValues,
    onBack: () -> Unit,
    onOpenLegacy: (String) -> Unit
) {
    var selected by remember { mutableIntStateOf(0) }
    val hubScroll = rememberScrollState()
    if (selected in 1..20) {
        when (selected) {
            1 -> PirMotionSimulation(padding, { selected = 0 })
            2 -> DigitalIoSimulation(padding, { selected = 0 })
            3 -> PotentiometerSimulation(padding, { selected = 0 })
            4 -> FlameAlarmSimulation(padding, { selected = 0 })
            5 -> GasAlarmSimulation(padding, { selected = 0 })
            6 -> TankPumpSimulation(padding, { selected = 0 })
            7 -> SmartValveSimulation(padding, { selected = 0 })
            8 -> WeatherStationSimulation(padding, { selected = 0 })
            9 -> NightLightSimulation(padding, { selected = 0 })
            10 -> TrafficLightSimulation(padding, { selected = 0 })
            11 -> ServoDoorSimulation(padding, { selected = 0 })
            12 -> TankOverflowSimulation(padding, { selected = 0 })
            13 -> UltrasonicRadarSimulation(padding, { selected = 0 })
            14 -> ParkingAssistantSimulation(padding, { selected = 0 })
            15 -> TemperatureFanSimulation(padding, { selected = 0 })
            16 -> LineFollowerSimulation(padding, { selected = 0 })
            17 -> StepperPositionSimulation(padding, { selected = 0 })
            18 -> InfraredRemoteSimulation(padding, { selected = 0 })
            19 -> BatteryMonitorSimulation(padding, { selected = 0 })
            20 -> EncoderSpeedSimulation(padding, { selected = 0 })
        }
        return
    }

    ToolScaffold(
        padding = padding,
        title = "Arduino Project Playground",
        subtitle = "20 guided project models. Change an input, watch the visual response and connect it to the Arduino logic.",
        backLabel = "STEM learning",
        onBack = onBack,
        scrollState = hubScroll
    ) {
        ToolCard("Your virtual workbench", "All 20 Arduino projects are native, animated simulations. Change an input and watch the circuit respond. Each is a simplified teaching model, not an exact hardware emulator.") {
            Text("CHOOSE A PROJECT", color = Brand.teal, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            arduinoProjects.forEach { project ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    colors = CardDefaults.cardColors(containerColor = Brand.pale),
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
                            modifier = Modifier.size(36.dp).background(Brand.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(project.number.toString().padStart(2, '0'), color = Brand.teal, fontWeight = FontWeight.ExtraBold)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(project.title, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(project.category, color = Brand.muted, fontSize = 10.sp)
                        }
                        Text(if (project.native) "NATIVE  ›" else "OPEN  ›", color = Brand.teal, fontWeight = FontWeight.Bold, fontSize = 10.sp)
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
    soundActive: Boolean = false,
    soundPattern: SimulationSoundPattern = SimulationSoundPattern.ALARM,
    soundEvent: String? = null,
    content: @Composable () -> Unit
) {
    ToolScaffold(padding, title, subtitle, "Project playground", onBack) {
        var soundEnabled by remember { mutableStateOf(true) }
        SimulationSoundController(soundActive, soundEnabled, soundPattern, soundEvent)
        ToolCard("Simulation sound") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text(if (soundEnabled) "Speaker enabled" else "Sound muted", color = Brand.ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Uses your phone's media volume", color = Brand.muted, fontSize = 11.sp)
                }
                TextButton(onClick = { soundEnabled = !soundEnabled }) {
                    Text(if (soundEnabled) "🔊 Sound ON" else "🔇 Brand.muted")
                }
            }
        }
        content()
    }
}

@Composable
private fun ScenePanel(title: String, status: String, content: @Composable () -> Unit) {
    ToolCard(title, status) {
        Box(
            modifier = Modifier.fillMaxWidth().background(Brand.pale, RoundedCornerShape(15.dp)).padding(14.dp),
            contentAlignment = Alignment.Center
        ) { content() }
    }
}

@Composable
private fun SceneNode(label: String, symbol: String, active: Boolean = false) {
    Column(
        modifier = Modifier.background(if (active) Brand.correct else Brand.surface, RoundedCornerShape(12.dp)).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(symbol, fontSize = 26.sp)
        Text(label, color = Brand.ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(if (active) "ACTIVE" else "IDLE", color = if (active) Brand.teal else Brand.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SceneArrow() {
    Text("→", color = Brand.teal, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
}

@Composable
private fun StateLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Brand.muted, fontSize = 12.sp)
        Text(value, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
    SimulationScaffold(padding, "01 · Motion-activated security light", "A PIR sensor detects a change in infrared energy. Its digital output triggers the light and buzzer.", onBack, soundActive = active) {
        ScenePanel("ROOM SIMULATION", if (active) "MOTION DETECTED · OUTPUT HIGH" else "AREA CLEAR · SENSOR IDLE") {
            PirScene(active)
        }
        ToolCard("Try the sensor") {
            StateLine("PIR output", if (active) "HIGH · MOTION" else "LOW · NO MOTION")
            StateLine("LED / buzzer", if (active) "ON" else "OFF")
            StateLine("Hold time", "$hold seconds")
            Text("Output hold time", color = Brand.ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Slider(hold.toFloat(), { hold = it.roundToInt().coerceIn(2, 15) }, valueRange = 2f..15f)
            Button(onClick = { movement++; active = true }, modifier = Modifier.fillMaxWidth()) { Text("Make person move") }
            TextButton(onClick = { active = false; hold = 5 }) { Text("Reset simulation") }
            HintText("Each movement retriggers the simplified hold timer. Real PIR modules detect changes in infrared energy; they do not identify a person.")
        }
        ToolCard("Arduino logic") {
            Text("if (motionDetected) { digitalWrite(LED, HIGH); digitalWrite(BUZZER, HIGH); } else { digitalWrite(LED, LOW); digitalWrite(BUZZER, LOW); }", color = Brand.ink, fontSize = 11.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun DigitalIoSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    SimulationScaffold(padding, "02 · Digital read & digital write", "A push button is read on a digital input. The Arduino copies that logic state to an LED output.", onBack) {
        ScenePanel("ARDUINO INPUT / OUTPUT", if (pressed) "INPUT HIGH · OUTPUT HIGH" else "INPUT LOW · OUTPUT LOW") {
            DigitalIoScene(pressed)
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
        ToolCard("Arduino logic") { Text("int buttonState = digitalRead(2);\ndigitalWrite(13, buttonState);", color = Brand.ink, fontSize = 12.sp) }
    }
}

@Composable
private fun PotentiometerSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var position by remember { mutableIntStateOf(50) }
    val raw = (position * 1023f / 100f).roundToInt()
    val pwm = (raw * 255f / 1023f).roundToInt()
    SimulationScaffold(padding, "03 · Potentiometer to LED dimmer", "A variable voltage is converted by the ADC, then mapped to a PWM output that controls LED brightness.", onBack) {
        ScenePanel("LIVE ANALOG-TO-PWM MODEL", "Turn the potentiometer and watch the LED respond") {
            PotentiometerScene(position)
        }
        ToolCard("Adjust the potentiometer") {
            Text("Position · $position%", color = Brand.ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Slider(position.toFloat(), { position = it.roundToInt() }, valueRange = 0f..100f)
            StateLine("analogRead(A0)", "$raw / 1023")
            StateLine("analogWrite(PWM)", "$pwm / 255")
            StateLine("LED brightness", "$position%")
            TextButton(onClick = { position = 50 }) { Text("Reset to 50%") }
            HintText("On an Arduino Uno, analogRead() is 10-bit (0–1023). analogWrite() uses an 8-bit PWM value (0–255) on supported pins.")
        }
        ToolCard("Arduino logic") { Text("int sensor = analogRead(A0);\nint brightness = map(sensor, 0, 1023, 0, 255);\nanalogWrite(9, brightness);", color = Brand.ink, fontSize = 12.sp) }
    }
}

@Composable
private fun FlameAlarmSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var intensity by remember { mutableIntStateOf(0) }
    val alarm = intensity >= 45
    SimulationScaffold(padding, "04 · Flame detection alarm", "A flame sensor provides an infrared signal. The Arduino compares it with an example threshold and activates an alarm output.", onBack, soundActive = alarm) {
        ScenePanel("FLAME SENSOR MONITOR", if (alarm) "FLAME SIGNAL DETECTED · ALARM" else "NO FLAME DETECTED") {
            FlameScene(intensity, alarm)
        }
        ToolCard("Change infrared intensity") {
            Slider(intensity.toFloat(), { intensity = it.roundToInt() }, valueRange = 0f..100f)
            StateLine("Sensor output", if (alarm) "HIGH · FLAME SIGNAL" else "LOW · CLEAR")
            StateLine("Alarm output", if (alarm) "ON · ALERT" else "OFF")
            StateLine("Example threshold", "45%")
            TextButton(onClick = { intensity = 0 }) { Text("Reset simulation") }
            HintText("Learning model only. Real fire detection requires certified smoke/heat systems and correct installation. Never test a sensor with an open flame.")
        }
        ToolCard("Arduino logic") { Text("if (flameSignal >= threshold) {\n  digitalWrite(BUZZER, HIGH);\n} else {\n  digitalWrite(BUZZER, LOW);\n}", color = Brand.ink, fontSize = 12.sp) }
    }
}

@Composable
private fun GasAlarmSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var gas by remember { mutableIntStateOf(100) }
    var threshold by remember { mutableIntStateOf(600) }
    val adc = ((gas - 100) * 1023f / 1900f).roundToInt()
    val alarm = gas >= threshold
    val gauge = ((gas - 100) / 1900f).coerceIn(0.03f, 1f)
    SimulationScaffold(padding, "05 · Gas & smoke leak alarm", "Explore an MQ-2 sensor model, an adjustable threshold and the buzzer response.", onBack, soundActive = alarm) {
        ScenePanel("MQ-2 GAS SENSOR", if (alarm) "GAS LEVEL ABOVE SETPOINT" else "AIR QUALITY NORMAL") {
            GasScene(gas, threshold, alarm)
        }
        ToolCard("Adjust the simulated readings") {
            Text("Gas concentration · $gas ppm (illustrative)", color = Brand.ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Slider(gas.toFloat(), { gas = it.roundToInt().coerceIn(100, 2000) }, valueRange = 100f..2000f)
            Text("Alarm threshold · $threshold ppm", color = Brand.ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Slider(threshold.toFloat(), { threshold = (it / 50f).roundToInt() * 50 }, valueRange = 300f..1500f)
            StateLine("Illustrative ADC", "$adc / 1023")
            StateLine("Buzzer", if (alarm) "ON · ALERT" else "OFF")
            TextButton(onClick = { gas = 100; threshold = 600 }) { Text("Reset simulation") }
            HintText("MQ-2 sensors need warm-up and calibration. These ppm values are illustrative, not calibrated measurements. Do not use this model or an uncalibrated MQ-2 as a life-safety detector.")
        }
        ToolCard("Arduino logic") { Text("int reading = analogRead(A0);\nif (reading >= alarmThreshold) {\n  digitalWrite(BUZZER, HIGH);\n}", color = Brand.ink, fontSize = 12.sp) }
    }
}


@Composable
private fun TankPumpSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var level by remember { mutableIntStateOf(65) }
    var low by remember { mutableIntStateOf(30) }
    var high by remember { mutableIntStateOf(90) }
    var auto by remember { mutableStateOf(true) }
    var pumpOn by remember { mutableStateOf(false) }
    SimulationScaffold(padding, "06 · Automatic tank filling pump", "A level sensor starts the pump at a low threshold and stops it at a higher threshold.", onBack, soundActive = pumpOn, soundPattern = SimulationSoundPattern.MOTOR) {
        ScenePanel("WATER TANK CONTROL", if (pumpOn) "PUMP RUNNING · FILLING TANK" else "TANK LEVEL OK · PUMP OFF") {
            TankPumpScene(level, low, high, pumpOn)
        }
        ToolCard("Adjust tank and thresholds") {
            Text("Tank level · $level%", color = Brand.ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Slider(level.toFloat(), { v ->
                level = v.roundToInt()
                if (auto) { if (level <= low) pumpOn = true; if (level >= high) pumpOn = false }
            }, valueRange = 0f..100f)
            Text("Pump ON below · $low%", color = Brand.ink, fontSize = 12.sp)
            Slider(low.toFloat(), { low = it.roundToInt().coerceIn(10, 60); if (auto && level <= low) pumpOn = true }, valueRange = 10f..60f)
            Text("Pump OFF at · $high%", color = Brand.ink, fontSize = 12.sp)
            Slider(high.toFloat(), { high = it.roundToInt().coerceIn(low + 5, 100); if (level >= high) pumpOn = false }, valueRange = (low + 5).toFloat()..100f)
            StateLine("Operating mode", if (auto) "AUTOMATIC" else "MANUAL / HOLD")
            StateLine("Pump output", if (pumpOn) "ON · FILLING" else "OFF")
            Button(onClick = { auto = !auto }, modifier = Modifier.fillMaxWidth()) { Text(if (auto) "Disable automatic mode" else "Enable automatic mode") }
            TextButton(onClick = { level = 65; low = 30; high = 90; auto = true; pumpOn = false }) { Text("Reset simulation") }
            HintText("Two thresholds create hysteresis, reducing rapid switching around one setpoint. Real pumps need a correctly rated driver or contactor, protection and dry-run safeguards.")
        }
    }
}

@Composable
private fun SmartValveSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var moisture by remember { mutableIntStateOf(55) }
    var threshold by remember { mutableIntStateOf(35) }
    var automatic by remember { mutableStateOf(true) }
    var manualOpen by remember { mutableStateOf(false) }
    var valveOpen by remember { mutableStateOf(false) }
    SimulationScaffold(padding, "07 · Sensor-controlled smart valve", "A soil-moisture sensor controls an irrigation valve. Dry soil opens the valve; wetter soil closes it.", onBack) {
        ScenePanel("SMART IRRIGATION", if (valveOpen) "SOIL DRY · VALVE OPEN" else "MOISTURE OK · VALVE CLOSED") {
            SmartValveScene(moisture, threshold, valveOpen)
        }
        ToolCard("Control the watering system") {
            Text("Soil moisture · $moisture%", color = Brand.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Slider(moisture.toFloat(), { v ->
                moisture = v.roundToInt()
                if (automatic) { if (moisture < threshold) valveOpen = true; if (moisture >= (threshold + 15).coerceAtMost(100)) valveOpen = false }
            }, valueRange = 0f..100f)
            Text("Open valve below · $threshold%", color = Brand.ink, fontSize = 12.sp)
            Slider(threshold.toFloat(), { threshold = it.roundToInt().coerceIn(10, 70); if (automatic && moisture < threshold) valveOpen = true }, valueRange = 10f..70f)
            StateLine("Mode", if (automatic) "AUTOMATIC" else "MANUAL")
            StateLine("Valve", if (valveOpen) "OPEN · WATERING" else "CLOSED")
            Button(onClick = { automatic = !automatic; if (automatic) { if (moisture < threshold) valveOpen = true; if (moisture >= threshold + 15) valveOpen = false } else manualOpen = valveOpen }, modifier = Modifier.fillMaxWidth()) { Text(if (automatic) "Switch to manual" else "Switch to automatic") }
            Button(onClick = { automatic = false; manualOpen = !manualOpen; valveOpen = manualOpen }, modifier = Modifier.fillMaxWidth()) { Text(if (manualOpen) "Manual override: close valve" else "Manual override: open valve") }
            TextButton(onClick = { moisture = 55; threshold = 35; automatic = true; manualOpen = false; valveOpen = false }) { Text("Reset simulation") }
            HintText("The automatic model uses a 15-point closing band to prevent rapid valve switching. Real irrigation should include a maximum watering time, leak detection and manual shut-off.")
        }
    }
}

@Composable
private fun WeatherStationSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var temperature by remember { mutableIntStateOf(26) }
    var humidity by remember { mutableIntStateOf(55) }
    val environment = when { temperature >= 35 -> "HOT ENVIRONMENT"; temperature <= 16 -> "COLD ENVIRONMENT"; humidity >= 75 -> "HUMID ENVIRONMENT"; humidity <= 30 -> "DRY ENVIRONMENT"; else -> "COMFORTABLE ROOM" }
    SimulationScaffold(padding, "08 · Weather station with 16×2 LCD", "A DHT22 sensor sends temperature and humidity readings to an Arduino, which updates a character LCD.", onBack) {
        ScenePanel("VIRTUAL ROOM + LCD", environment) {
            WeatherScene(temperature, humidity)
        }
        ToolCard("Change the environment") {
            Text("Temperature · $temperature°C", color = Brand.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Slider(temperature.toFloat(), { temperature = it.roundToInt() }, valueRange = 0f..50f)
            Text("Relative humidity · $humidity%", color = Brand.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Slider(humidity.toFloat(), { humidity = it.roundToInt() }, valueRange = 10f..100f)
            StateLine("Sensor", "DHT22")
            StateLine("LCD line 1", "Temp: $temperature C")
            StateLine("LCD line 2", "Humidity: $humidity %")
            TextButton(onClick = { temperature = 26; humidity = 55 }) { Text("Reset readings") }
            HintText("The display model truncates each line to 16 characters. DHT22 is used here; DHT11 has a narrower range and lower resolution.")
        }
    }
}

@Composable
private fun NightLightSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var light by remember { mutableIntStateOf(80) }
    var threshold by remember { mutableIntStateOf(30) }
    val adc = (light * 1023f / 100f).roundToInt()
    val lampOn = light < threshold
    SimulationScaffold(padding, "09 · Automatic night light", "An LDR changes resistance with light. The Arduino switches a lamp on when the environment becomes dark.", onBack) {
        ScenePanel("DAY / NIGHT LIGHT CONTROL", if (lampOn) "DARK · LIGHT ON" else "DAYLIGHT · LIGHT OFF") {
            NightLightScene(light, threshold, lampOn)
        }
        ToolCard("Adjust light level") {
            Text("Ambient light · $light%", color = Brand.ink, fontSize = 12.sp)
            Slider(light.toFloat(), { light = it.roundToInt() }, valueRange = 0f..100f)
            Text("Darkness threshold · $threshold%", color = Brand.ink, fontSize = 12.sp)
            Slider(threshold.toFloat(), { threshold = it.roundToInt() }, valueRange = 5f..80f)
            StateLine("ADC reading", "$adc / 1023")
            StateLine("Night light", if (lampOn) "ON" else "OFF")
            TextButton(onClick = { light = 80; threshold = 30 }) { Text("Reset simulation") }
            HintText("This divider model makes ADC readings rise with brightness. The ADC direction changes if the LDR and fixed resistor swap positions.")
        }
    }
}

@Composable
private fun TrafficLightSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    val names = listOf("RED", "GREEN", "YELLOW")
    val labels = listOf("STOP", "GO", "PREPARE")
    val durations = listOf(5, 5, 2)
    LaunchedEffect(running, index) {
        if (running) {
            delay(durations[index] * 1000L)
            index = (index + 1) % 3
        }
    }
    SimulationScaffold(padding, "10 · Traffic light controller", "A simple timed sequence coordinates red, green and yellow digital outputs.", onBack) {
        ScenePanel("TRAFFIC SIGNAL", "CONTROLLER STATE · ${names[index]}") {
            TrafficScene(index)
        }
        ToolCard("Run the sequence") {
            StateLine("Active output", names[index])
            StateLine("Signal instruction", labels[index])
            StateLine("Sequence", if (running) "RUNNING" else "PAUSED")
            Button(onClick = { running = !running }, modifier = Modifier.fillMaxWidth()) { Text(if (running) "Pause sequence" else "Start sequence") }
            TextButton(onClick = { running = false; index = (index + 1) % 3 }) { Text("Next state") }
            TextButton(onClick = { running = false; index = 0 }) { Text("Reset to red") }
            HintText("The teaching sequence uses 5 seconds red, 5 seconds green and 2 seconds yellow. Responsive Arduino projects should use millis() or a non-blocking timer rather than delay().")
        }
    }
}


@Composable
private fun ServoDoorSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    var visitor by remember { mutableStateOf(false) }
    LaunchedEffect(open, visitor) {
        if (open && visitor) {
            delay(3000)
            open = false
            visitor = false
        }
    }
    SimulationScaffold(padding, "11 · Automatic door opener", "A proximity sensor detects a visitor. The Arduino commands a servo to open the door, then closes it after the area clears.", onBack, soundEvent = if (open) "door-open" else null) {
        ScenePanel("AUTOMATIC DOOR", if (open) "VISITOR DETECTED · DOOR OPEN" else "DOOR CLOSED · STANDBY") {
            DoorScene(open, visitor)
        }
        ToolCard("Test the door") {
            StateLine("Sensor", if (visitor) "VISITOR DETECTED" else "CLEAR")
            StateLine("Servo angle", if (open) "90° · OPEN" else "0° · CLOSED")
            Button(onClick = { visitor = true; open = true }, modifier = Modifier.fillMaxWidth()) { Text("Detect visitor") }
            TextButton(onClick = { visitor = false; open = false }) { Text("Reset door") }
            HintText("The door closes after a short three-second simulated hold. Use a suitable external supply for real servos; do not power larger servos directly from an Arduino I/O pin.")
        }
    }
}

@Composable
private fun TankOverflowSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var level by remember { mutableIntStateOf(65) }
    var threshold by remember { mutableIntStateOf(90) }
    val alarm = level >= threshold
    SimulationScaffold(padding, "12 · Water tank overflow alarm", "A high-level sensor warns the operator when the tank approaches its configured maximum level.", onBack, soundActive = alarm) {
        ScenePanel("TANK LEVEL MONITOR", if (alarm) "HIGH LEVEL · BUZZER ON" else "LEVEL NORMAL · BUZZER OFF") {
            TankOverflowScene(level, threshold, alarm)
        }
        ToolCard("Set the alarm level") {
            Text("Tank water level · $level%", color = Brand.ink, fontSize = 12.sp)
            Slider(level.toFloat(), { level = it.roundToInt() }, valueRange = 0f..100f)
            Text("Alarm threshold · $threshold%", color = Brand.ink, fontSize = 12.sp)
            Slider(threshold.toFloat(), { threshold = it.roundToInt().coerceIn(50, 100) }, valueRange = 50f..100f)
            StateLine("Alarm output", if (alarm) "ON · HIGH LEVEL" else "OFF")
            TextButton(onClick = { level = 65; threshold = 90 }) { Text("Reset simulation") }
            HintText("The buzzer activates when the measured level reaches or exceeds the high-level setpoint. Real systems should include sensor-fault handling and an independent overflow safeguard.")
        }
    }
}

@Composable
private fun UltrasonicRadarSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var angle by remember { mutableIntStateOf(90) }
    var bearing by remember { mutableIntStateOf(125) }
    var distance by remember { mutableIntStateOf(80) }
    val hit = kotlin.math.abs(angle - bearing) <= 8
    SimulationScaffold(padding, "13 · Ultrasonic servo radar", "A servo aims an ultrasonic sensor. The model reports an echo only when the beam points close to the target bearing.", onBack) {
        ScenePanel("TOP-DOWN RADAR VIEW", if (hit) "TARGET IN BEAM · ECHO RECEIVED" else "SENSOR AIMING · NO TARGET") {
            RadarScene(angle, bearing, distance, hit)
        }
        ToolCard("Aim the sensor") {
            Text("Servo angle · $angle°", color = Brand.ink, fontSize = 12.sp)
            Slider(angle.toFloat(), { angle = it.roundToInt() }, valueRange = 0f..180f)
            Text("Target bearing · $bearing°", color = Brand.ink, fontSize = 12.sp)
            Slider(bearing.toFloat(), { bearing = it.roundToInt() }, valueRange = 0f..180f)
            Text("Target distance · $distance cm", color = Brand.ink, fontSize = 12.sp)
            Slider(distance.toFloat(), { distance = it.roundToInt() }, valueRange = 15f..200f)
            StateLine("Echo", if (hit) "DETECTED" else "NO ECHO")
            StateLine("Measured range", if (hit) "$distance cm" else "—")
            Button(onClick = { angle = bearing }, modifier = Modifier.fillMaxWidth()) { Text("Sweep to target") }
            TextButton(onClick = { angle = 90; bearing = 125; distance = 80 }) { Text("Reset radar") }
            HintText("The simplified scanner accepts a target when the servo beam is within ±8° of its bearing. This is an angle-and-range teaching model, not a full radar or ultrasonic waveform emulator.")
        }
    }
}

@Composable
private fun ParkingAssistantSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var distance by remember { mutableIntStateOf(100) }
    val danger = distance <= 20
    val caution = distance <= 60
    val echo = distance * 58f / 1000f
    SimulationScaffold(padding, "14 · Ultrasonic parking assistant", "Move a virtual car toward an obstacle. The distance reading changes the warning zone and buzzer pattern.", onBack, soundActive = true, soundPattern = if (danger) SimulationSoundPattern.CONTINUOUS else if (caution) SimulationSoundPattern.PARKING_FAST else SimulationSoundPattern.PARKING_SLOW) {
        ScenePanel("REVERSE PARKING VIEW", if (danger) "TOO CLOSE · STOP" else if (caution) "OBSTACLE APPROACHING" else "SAFE DISTANCE") {
            ParkingScene(distance)
        }
        ToolCard("Move the virtual car") {
            Text("Distance to obstacle · $distance cm", color = Brand.ink, fontSize = 12.sp)
            Slider(distance.toFloat(), { distance = it.roundToInt() }, valueRange = 2f..150f)
            StateLine("Echo time", "${"%.2f".format(echo)} ms")
            StateLine("Warning", if (danger) "STOP" else if (caution) "CAUTION" else "SAFE")
            StateLine("Beeper", if (danger) "CONTINUOUS" else if (caution) "FAST" else "SLOW / OFF")
            TextButton(onClick = { distance = 100 }) { Text("Reset distance") }
            HintText("The model uses an approximate round-trip sound time of 58 microseconds per centimetre. Real sensor readings depend on temperature, target shape and sensor limits.")
        }
    }
}

@Composable
private fun TemperatureFanSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var temperature by remember { mutableIntStateOf(28) }
    var setpoint by remember { mutableIntStateOf(27) }
    val pwm = ((temperature - setpoint) * 18).coerceIn(0, 100)
    val cooling = when { pwm == 0 -> "OFF"; pwm < 35 -> "LOW"; pwm < 70 -> "MEDIUM"; else -> "HIGH" }
    SimulationScaffold(padding, "15 · Temperature-controlled fan", "A proportional controller increases fan PWM as room temperature rises above the setpoint.", onBack) {
        ScenePanel("ROOM COOLING SIMULATION", if (pwm > 0) "FAN RUNNING · $cooling SPEED" else "BELOW SETPOINT · FAN OFF") {
            FanScene(temperature, setpoint, pwm)
        }
        ToolCard("Adjust temperature control") {
            Text("Room temperature · $temperature°C", color = Brand.ink, fontSize = 12.sp)
            Slider(temperature.toFloat(), { temperature = it.roundToInt() }, valueRange = 15f..45f)
            Text("Fan setpoint · $setpoint°C", color = Brand.ink, fontSize = 12.sp)
            Slider(setpoint.toFloat(), { setpoint = it.roundToInt() }, valueRange = 18f..35f)
            StateLine("PWM output", "$pwm%")
            StateLine("Motor state", if (pwm > 0) "ON" else "OFF")
            StateLine("Cooling demand", cooling)
            TextButton(onClick = { temperature = 28; setpoint = 27 }) { Text("Reset simulation") }
            HintText("This is an illustrative proportional model: PWM = clamp((temperature − setpoint) × 18, 0, 100). Real fan drivers require a suitable transistor or MOSFET and appropriate motor protection.")
        }
    }
}


@Composable
private fun LineFollowerSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var left by remember { mutableStateOf(false) }
    var right by remember { mutableStateOf(false) }
    val leftMotor: Int
    val rightMotor: Int
    val action: String
    val explanation: String
    when {
        left && right -> { leftMotor = 65; rightMotor = 65; action = "FORWARD"; explanation = "Both sensors detect the black line. The robot drives forward with matching motor speeds." }
        left -> { leftMotor = 28; rightMotor = 72; action = "TURN LEFT"; explanation = "Only the left sensor sees the line. The controller slows the left wheel and speeds up the right wheel to steer left." }
        right -> { leftMotor = 72; rightMotor = 28; action = "TURN RIGHT"; explanation = "Only the right sensor sees the line. The controller slows the right wheel and speeds up the left wheel to steer right." }
        else -> { leftMotor = 0; rightMotor = 0; action = "STOP"; explanation = "Both sensors see the white floor. The basic controller stops because it cannot locate the line." }
    }
    SimulationScaffold(padding, "16 · Two-sensor line follower", "Change what the left and right infrared sensors see. Observe how the controller steers the robot.", onBack) {
        ScenePanel("ROBOT TRACK · TOP VIEW", action) {
            LineFollowerScene(left, right, leftMotor, rightMotor)
        }
        ToolCard("Set sensor states") {
            StateLine("Left sensor", if (left) "BLACK LINE" else "WHITE FLOOR")
            Button(onClick = { left = !left }, modifier = Modifier.fillMaxWidth()) { Text("Toggle left sensor") }
            StateLine("Right sensor", if (right) "BLACK LINE" else "WHITE FLOOR")
            Button(onClick = { right = !right }, modifier = Modifier.fillMaxWidth()) { Text("Toggle right sensor") }
            StateLine("Left motor", "$leftMotor%")
            StateLine("Controller action", action)
            StateLine("Right motor", "$rightMotor%")
            Text(explanation, color = Brand.muted, fontSize = 12.sp, lineHeight = 18.sp)
            TextButton(onClick = { left = false; right = false }) { Text("Reset sensors") }
            HintText("This is a basic two-sensor truth-table model. A real robot may need calibrated thresholds and more sensors for smoother curves. Some modules have inverted logic.")
        }
    }
}

@Composable
private fun StepperPositionSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var target by remember { mutableIntStateOf(90) }
    var mode by remember { mutableIntStateOf(1) }
    var position by remember { mutableIntStateOf(0) }
    val pulses = (kotlin.math.abs(target - position) / 360f * 200f * mode).roundToInt()
    SimulationScaffold(padding, "17 · Stepper motor positioning", "Set a target angle and explore how step resolution changes the number of pulses required.", onBack) {
        ScenePanel("STEPPER MOTOR", if (target == position) "POSITION REACHED" else "TARGET READY · $pulses PULSES") {
            StepperScene(position, target, mode)
        }
        ToolCard("Set the movement") {
            Text("Target angle · $target°", color = Brand.ink, fontSize = 12.sp)
            Slider(target.toFloat(), { target = it.roundToInt() }, valueRange = -180f..180f)
            Text("Step resolution", color = Brand.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            listOf(1, 2, 4, 8).forEach { m ->
                Button(onClick = { mode = m }, modifier = Modifier.fillMaxWidth(), enabled = mode != m) {
                    Text(when (m) { 1 -> "Full step · 200/rev"; 2 -> "Half step · 400/rev"; 4 -> "Quarter step · 800/rev"; else -> "Eighth step · 1600/rev" })
                }
            }
            StateLine("Step angle", "${(1.8 / mode).toFloat()}°")
            StateLine("Required pulses", "$pulses")
            StateLine("Current position", "$position°")
            Button(onClick = { position = target }, modifier = Modifier.fillMaxWidth()) { Text("Move to target") }
            TextButton(onClick = { position = 0; target = 90; mode = 1 }) { Text("Zero position / reset") }
            HintText("The model assumes a 1.8° motor (200 full steps per revolution). Real accuracy depends on torque, driver current, acceleration and missed-step prevention.")
        }
    }
}

@Composable
private fun InfraredRemoteSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var command by remember { mutableStateOf("") }
    val codes = mapOf("POWER" to "0xFFA25D", "UP" to "0xFF629D", "MODE" to "0xFFE21D", "LEFT" to "0xFF22DD", "OK" to "0xFF02FD", "RIGHT" to "0xFFC23D", "DOWN" to "0xFFA857")
    val actions = mapOf("POWER" to "Toggle main output", "UP" to "Increase setting", "MODE" to "Change operating mode", "LEFT" to "Move left", "OK" to "Confirm selection", "RIGHT" to "Move right", "DOWN" to "Decrease setting")
    SimulationScaffold(padding, "18 · Infrared remote control", "Press a virtual remote key and watch the receiver decode a command and map it to an action.", onBack, soundEvent = command.takeIf { it.isNotEmpty() }) {
        ScenePanel("IR TRANSMITTER → RECEIVER", if (command.isEmpty()) "POINT REMOTE AT RECEIVER" else "COMMAND RECEIVED · $command") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IrRemoteScene(command, codes[command] ?: "")
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("POWER", "UP", "MODE", "LEFT", "OK", "RIGHT", "DOWN").forEach { key ->
                        Button(onClick = { command = key }) { Text(key, fontSize = 11.sp) }
                    }
                }
            }
        }
        ToolCard("Decoded signal") {
            StateLine("Command", command.ifEmpty { "NONE" })
            StateLine("Example HEX", codes[command] ?: "—")
            StateLine("Mapped action", actions[command] ?: "No action")
            TextButton(onClick = { command = "" }) { Text("Clear receiver") }
            HintText("Codes are illustrative. Actual values depend on the remote protocol and manufacturer. The receiver decodes modulated infrared pulses; your sketch decides what each command does.")
        }
    }
}

@Composable
private fun BatteryMonitorSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var voltage by remember { mutableIntStateOf(117) }
    var current by remember { mutableIntStateOf(10) }
    val volts = voltage / 10f
    val amps = current / 10f
    val divider = volts / 3f
    val adc = (divider / 5f * 1023f).roundToInt()
    val percent = (((volts - 9.6f) / 3f) * 100f).toInt().coerceIn(0, 100)
    val low = volts <= 10.5f
    val warning = volts <= 11f
    SimulationScaffold(padding, "19 · Battery voltage monitor", "Explore a voltage-divider ADC reading, a rough voltage estimate and a low-voltage warning.", onBack, soundActive = warning) {
        ScenePanel("BATTERY MONITOR", if (low) "LOW VOLTAGE · DISCONNECT LOAD" else if (warning) "BATTERY VOLTAGE FALLING" else "BATTERY LEVEL NORMAL") {
            BatteryScene(volts, amps, divider, adc, percent, low, warning)
        }
        ToolCard("Change battery conditions") {
            Text("Battery voltage · ${"%.1f".format(volts)} V", color = Brand.ink, fontSize = 12.sp)
            Slider(voltage.toFloat(), { voltage = (it / 1f).roundToInt() }, valueRange = 90f..126f)
            Text("Load current · ${"%.1f".format(amps)} A", color = Brand.ink, fontSize = 12.sp)
            Slider(current.toFloat(), { current = it.roundToInt() }, valueRange = 0f..50f)
            StateLine("Divider output (3:1)", "${"%.2f".format(divider)} V")
            StateLine("ADC reading (5 V ref)", "$adc / 1023")
            StateLine("Estimated charge", "$percent%")
            StateLine("Load power", "${"%.1f".format(volts * amps)} W")
            TextButton(onClick = { voltage = 117; current = 10 }) { Text("Reset simulation") }
            HintText("The 3:1 divider and percentage are illustrative. Never connect a battery directly to an Arduino analog pin. Use a correctly rated divider and common ground; voltage alone is not a precise state-of-charge measurement.")
        }
    }
}

@Composable
private fun EncoderSpeedSimulation(padding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    var rpm by remember { mutableIntStateOf(120) }
    var ppr by remember { mutableIntStateOf(20) }
    val hz = rpm * ppr / 60f
    val period = if (hz > 0f) 1000f / hz else 0f
    SimulationScaffold(padding, "20 · Wheel encoder speed counter", "Change wheel RPM and encoder resolution to calculate pulse frequency and pulse period.", onBack) {
        ScenePanel("ROTATIONAL SPEED", if (rpm > 0) "ENCODER PULSES DETECTED" else "NO PULSES · MOTOR STOPPED") {
            EncoderScene(rpm, ppr, hz)
        }
        ToolCard("Adjust encoder inputs") {
            Text("Motor speed · $rpm RPM", color = Brand.ink, fontSize = 12.sp)
            Slider(rpm.toFloat(), { rpm = it.roundToInt() }, valueRange = 0f..300f)
            Text("Encoder resolution", color = Brand.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            listOf(10, 20, 40, 60, 100, 200).forEach { value ->
                Button(onClick = { ppr = value }, modifier = Modifier.fillMaxWidth(), enabled = ppr != value) { Text("$value pulses / revolution") }
            }
            StateLine("Pulse frequency", "${"%.1f".format(hz)} Hz")
            StateLine("Pulse period", if (hz > 0f) "${"%.1f".format(period)} ms" else "—")
            StateLine("Counts per second", "${"%.1f".format(hz)}")
            TextButton(onClick = { rpm = 120; ppr = 20 }) { Text("Reset simulation") }
            HintText("Frequency = RPM × pulses per revolution ÷ 60. Quadrature decoding can provide more counts and direction information.")
        }
    }
}
