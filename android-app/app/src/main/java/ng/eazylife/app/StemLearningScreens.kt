package ng.eazylife.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val StemInk = Color(0xFF1A2E2B)
private val StemMuted = Color(0xFF647873)
private val StemTeal = Color(0xFF007A6B)
private val StemPale = Color(0xFFE5F7F2)
private val StemCanvas = Color(0xFFF5FBF9)

private data class StemLesson(
    val number: Int,
    val title: String,
    val description: String,
    val category: String,
    val slug: String
) {
    val url: String get() = "https://eazylife.ng/$slug"
}

private val stemLessons = listOf(
    StemLesson(1, "Potentiometer to LED", "Use a variable resistor as an input, read its position and control LED brightness with PWM.", "Circuit foundations", "stem-potentiometer-led.html"),
    StemLesson(2, "Component identification and polarity", "Recognise common components, read resistor values and identify polarised terminals.", "Circuit foundations", "stem-component-identification.html"),
    StemLesson(3, "Voltage, current and resistance", "Understand Ohm's law, compare series and parallel circuits, practise multimeter measurements and investigate battery configurations.", "Circuit foundations", "stem-voltage-current-resistance.html"),
    StemLesson(4, "Resistors in practical circuits", "Select resistors for LEDs, understand power ratings, explore voltage dividers and use resistors in practical signal circuits.", "Circuit foundations", "stem-resistors-practical-circuits.html"),
    StemLesson(5, "Diodes and LED circuits", "Understand diode polarity, forward and reverse bias, LED current limiting, rectification and protection circuits.", "Circuit foundations", "stem-diodes-led-circuits.html"),
    StemLesson(6, "Capacitors and energy storage", "Explore capacitor types, polarity, charge, stored energy, RC timing, filtering and safe measurement.", "Circuit foundations", "stem-capacitors-energy-storage.html"),
    StemLesson(7, "Inductors and Magnetic Fields", "Explore magnetic fields, inductance, stored energy, RL timing, switching transients and flyback protection.", "Circuit foundations", "stem-inductors-magnetic-fields.html"),
    StemLesson(8, "Transistors and Electronic Switching", "Explore BJT and MOSFET operation, switching, biasing, base and gate drive, relay and low-voltage motor control.", "Circuit foundations", "stem-transistors-electronic-switching.html"),
    StemLesson(9, "Operational Amplifiers and Basic Analog Circuits", "Learn op-amp terminals, feedback, comparators, amplification, signal conditioning and practical analog models.", "Circuit foundations", "stem-op-amps-analog-circuits.html"),
    StemLesson(10, "The 555 Timer: Timing, Oscillators and Control", "Build astable, monostable and bistable circuits; explore Schmitt-trigger action, pulse-width modulation, voltage-controlled oscillation and missing-pulse detection.", "Circuit foundations", "stem-555-timer-timing-oscillators.html"),
    StemLesson(11, "Power Supplies and Voltage Regulation", "Explore rectification, smoothing, linear regulators, buck converters, ripple, load regulation, thermal design and practical supply testing.", "Power and workshop", "stem-power-supplies-regulation.html"),
    StemLesson(12, "Power Supply Protection and Battery Systems", "Understand fuses, polarity protection, battery chemistry, series/parallel configurations, capacity, energy, runtime and safe battery use.", "Power and workshop", "stem-power-protection-battery-systems.html"),
    StemLesson(13, "Workshop Practice, Soldering and PCB Fundamentals", "Learn workshop safety, through-hole soldering, joint inspection, continuity testing, perfboard construction and PCB design fundamentals.", "Power and workshop", "stem-workshop-soldering-pcb.html"),
    StemLesson(14, "Workshop Measurement and Instrumentation", "Use a digital multimeter, understand oscilloscope waveforms, work with signal generators and interpret measurements safely.", "Power and workshop", "stem-workshop-measurement-instrumentation.html"),
    StemLesson(15, "Analog Sensors and Signal Conditioning", "Explore LDRs, thermistors, sensor dividers, ADC conversion, filtering, buffering and practical Arduino sensor interfaces.", "Sensors and embedded systems", "stem-analog-sensors-signal-conditioning.html"),
    StemLesson(16, "Digital Sensors and Communication Interfaces", "Understand digital outputs, logic levels, pull-ups, I²C, SPI, UART and practical Arduino sensor communication.", "Sensors and embedded systems", "stem-digital-sensors-communication-interfaces.html"),
    StemLesson(17, "Microcontrollers and Embedded Programming", "Understand MCU architecture, GPIO, ADC, PWM, timers, interrupts, memory and responsive Arduino firmware.", "Sensors and embedded systems", "stem-microcontrollers-embedded-programming.html"),
    StemLesson(18, "Embedded Systems Design and Real-Time Control", "Design reliable firmware with requirements, state machines, scheduling, deadlines, watchdogs, fault handling and feedback.", "Sensors and embedded systems", "stem-embedded-systems-real-time-control.html"),
    StemLesson(19, "Digital Control, Motor Control and Feedback Systems", "Explore PWM, H-bridges, encoders, open-loop and closed-loop speed control, and PI/PID fundamentals.", "Control and robotics", "stem-digital-control-motor-feedback.html"),
    StemLesson(20, "Robotics and Mechatronic Systems", "Understand robot architectures, differential-drive motion, sensors, actuators, integration and a practical line-following rover.", "Control and robotics", "stem-robotics-mechatronic-systems.html"),
    StemLesson(21, "Robotics Sensors, Navigation and Autonomy", "Explore sensor fusion, localisation, mapping, path planning, obstacle-aware behaviour and an autonomous rover practical.", "Control and robotics", "stem-robotics-sensors-navigation-autonomy.html"),
    StemLesson(22, "Wireless Communication and IoT Systems", "Explore Wi-Fi, Bluetooth, network architecture, HTTP, MQTT, IoT telemetry, security and a practical ESP32 local sensor dashboard.", "Wireless and IoT", "stem-wireless-communication-iot.html"),
    StemLesson(23, "Integrated Circuits and Logic Gates", "Understand IC packages, digital logic levels, AND, OR, NOT, NAND, NOR and XOR gates, truth tables and a practical 74HC08 circuit.", "Circuit foundations", "stem-integrated-circuits-logic-gates.html"),
    StemLesson(24, "Combinational Logic Design", "Design and simplify Boolean functions, use universal gates, explore multiplexers, decoders and adders, then build a practical half-adder.", "Circuit foundations", "stem-combinational-logic-design.html"),
    StemLesson(25, "Sequential Logic, Flip-Flops and Digital Memory", "Explore latches, D, JK and T flip-flops, clock timing, counters, shift registers and build a synchronous two-bit binary counter.", "Circuit foundations", "stem-sequential-logic-flip-flops-memory.html"),
    StemLesson(26, "Digital Displays and Human Interfaces", "Explore seven-segment displays, multiplexing, matrix keypads, LCDs, OLEDs and build an Arduino keypad-and-LCD interface.", "Circuit foundations", "stem-digital-displays-keypads-interfaces.html"),
    StemLesson(27, "DAC and Signal Generation", "Explore DAC resolution, R-2R ladders, PWM filtering, waveform generation and practical signal measurement.", "Circuit foundations", "stem-dac-signal-generation.html"),
    StemLesson(28, "Electronics Product Design", "Turn a real need into a testable product through requirements, architecture, component selection, prototyping and verification.", "Product design and applied projects", "stem-electronics-product-design.html"),
    StemLesson(29, "Applied Electronics Projects", "Apply circuit, embedded, sensing, control and robotics knowledge through practical project briefs, build stages and test evidence.", "Product design and applied projects", "stem-applied-electronics-projects.html")
)

@Composable
fun StemHomeScreen(padding: PaddingValues, onShop: () -> Unit) {
    var section by rememberSaveable { mutableStateOf("home") }
    var legacyProjectUrl by remember { mutableStateOf("https://eazylife.ng/stem-projects.html") }
    var selectedLesson by remember { mutableStateOf<StemLesson?>(null) }
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    // Scroll positions live here, above the early return below, so they survive opening a lesson or sub-screen.
    val homeListState = rememberLazyListState()
    val lessonsListState = rememberLazyListState()
    val toolsListState = rememberLazyListState()
    val chipScroll = rememberScrollState()

    BackHandler(enabled = selectedLesson != null || section != "home") {
        when {
            selectedLesson != null -> selectedLesson = null
            section == "legacy-project" -> section = "playground"
            section == "tool:resistor-colour" || section == "tool:resistor-practical" -> section = "tools"
            else -> section = "home"
        }
    }

    val categories = listOf("All") + stemLessons.map { it.category }.distinct()
    val filteredLessons = stemLessons.filter {
        (category == "All" || it.category == category) &&
            (search.isBlank() || (it.title + " " + it.description + " " + it.category).contains(search.trim(), true))
    }

    if (selectedLesson != null) {
        StemLessonDetailScreen(
            padding = padding,
            lesson = selectedLesson!!,
            onBack = { selectedLesson = null }
        )
        return
    }

    when (section) {
        "lab" -> StemLabScreen(
            padding = padding,
            onBack = { section = "home" },
            onOpenPlayground = { section = "playground" }
        )
        "playground" -> StemWebPageScreen(
            padding = padding,
            title = "Arduino Project Playground · 54 projects",
            url = "https://eazylife.ng/stem-projects.html",
            onBack = { section = "home" }
        )
        "legacy-project" -> StemWebPageScreen(padding, "Project Playground", legacyProjectUrl, onBack = { section = "playground" })
        "circuit-studio" -> StemWebPageScreen(padding, "Circuit Studio", "https://eazylife.ng/circuit-studio.html", onBack = { section = "home" })
        "tools" -> EngineeringToolsScreen(padding, onBack = { section = "home" }, onOpenTool = { section = it }, listState = toolsListState)
        "tool:resistor-colour" -> ResistorColourCodeScreen(padding, onBack = { section = "tools" })
        "tool:resistor-practical" -> PracticalResistorToolsScreen(padding, onBack = { section = "tools" })
        "lessons" -> {
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { section = "home" }) { Icon(Icons.Default.ArrowBack, null); Text(" STEM learning") }
                }
                Text("Lesson library", color = Brand.ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("29 independent modules. Choose a topic and learn at your own pace.", color = Brand.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
                OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search topics and skills") }, leadingIcon = { Icon(Icons.Default.Search, null) })
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(vertical = 10.dp).horizontalScroll(chipScroll)) {
                    categories.forEach { item ->
                        FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item, fontSize = 10.sp) })
                    }
                }
                LazyColumn(state = lessonsListState, contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(filteredLessons, key = { it.number }) { lesson ->
                        Card(modifier = Modifier.fillMaxWidth().clickable { selectedLesson = lesson }, shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = Brand.surface)) {
                            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("MODULE ${lesson.number.toString().padStart(2, '0')}  •  ${lesson.category.uppercase()}", color = Brand.teal, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(lesson.title, color = Brand.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(lesson.description, color = Brand.muted, fontSize = 12.sp, lineHeight = 17.sp)
                                Text("Open lesson  →", color = Brand.teal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (filteredLessons.isEmpty()) item { Text("No lessons match that search. Try another topic.", color = Brand.muted, modifier = Modifier.padding(16.dp)) }
                }
            }
        }
        else -> {
            LazyColumn(state = homeListState, modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                item {
                    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = StemTeal)) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text("EAZYLife • LEARNING BY DOING", color = Color.White.copy(alpha = .8f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("Curiosity becomes engineering.", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 31.sp)
                            Text("Explore electronics, robotics and engineering through experiments and practical lessons.", color = Color.White.copy(alpha = .92f), fontSize = 13.sp)
                        }
                    }
                }
                item {
                    StemEntryCard("Interactive STEM Lab", "Run three quick experiments and change values to see what happens.", Icons.Default.Science) { section = "lab" }
                }
                item {
                    StemEntryCard("Interactive Project Playground", "Explore all 54 interactive Arduino project simulations, with visual controls, live feedback and advanced robotics models.", Icons.Default.Memory) { section = "playground" }
                }
                item {
                    StemEntryCard("Engineering Tools", "Use electronics calculators and practical resistor tools for component selection and circuit calculations.", Icons.Default.Lightbulb) { section = "tools" }
                }
                item {
                    StemEntryCard("Circuit Studio", "Draw circuit diagrams, place components, connect wires and export your designs.", Icons.Default.Memory) { section = "circuit-studio" }
                }
                item {
                    StemEntryCard("Lesson library", "Browse 29 independent learning modules, with full lesson content inside the app.", Icons.Default.Book) { section = "lessons" }
                }
                item {
                    StemEntryCard("Practical guides", "Explore workshop practice, measurement, component handling and project learning.", Icons.Default.Memory) { section = "lessons"; category = "Power and workshop" }
                }
                item {
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Brand.surface)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("Open learning, at your pace", color = Brand.teal, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Lessons and experiments are free to explore. You do not need an account to learn.", color = Brand.ink, fontSize = 13.sp)
                            TextButton(onClick = onShop) { Icon(Icons.Default.ShoppingBag, null); Text("Explore components and tools") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineeringToolsScreen(
    padding: PaddingValues,
    onBack: () -> Unit,
    onOpenTool: (String) -> Unit,
    listState: LazyListState
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TextButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null); Text(" STEM learning") }
            Text("Engineering Tools", color = Brand.ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Practical electronics references and interactive calculators.", color = Brand.muted, fontSize = 13.sp)
        }
        item {
            StemEntryCard("Resistor Colour Code Calculator", "Decode 4-band and 5-band resistors, calculate tolerance ranges and find bands from a target resistance.", Icons.Default.Lightbulb) { onOpenTool("tool:resistor-colour") }
        }
        item {
            StemEntryCard("Resistors in Practical Circuits", "Calculate LED series resistors, resistor power, voltage dividers and practical biasing examples.", Icons.Default.Science) { onOpenTool("tool:resistor-practical") }
        }
        item {
            Text("More engineering calculators can be added here as they become available on the website.", color = Brand.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun StemEntryCard(title: String, description: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Brand.surface)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            Box(Modifier.size(46.dp).background(Brand.pale, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Brand.teal) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(description, color = Brand.muted, fontSize = 12.sp, lineHeight = 17.sp)
            }
            Icon(Icons.Default.ArrowOutward, null, tint = Brand.teal)
        }
    }
}

@Composable
private fun StemLessonDetailScreen(padding: PaddingValues, lesson: StemLesson, onBack: () -> Unit) {
    // Module 01 is a fully native Compose lesson; do not send it through the website WebView.
    when {
        lesson.number == 1 || lesson.slug.equals("stem-potentiometer-led.html", ignoreCase = true) ->
            PotentiometerLedLessonScreen(padding, onBack)

        lesson.number in 2..5 ->
            NativeFoundationLessonScreen(padding, lesson.number, onBack)

        lesson.number in 6..10 ->
            NativeAdvancedLessonScreen(padding, lesson.number, onBack)

        lesson.number in 11..17 ->
            NativeLaterLessonAScreen(padding, lesson.number, onBack)

        lesson.number in 18..23 ->
            NativeLaterLessonBScreen(padding, lesson.number, onBack)

        lesson.number in 24..29 ->
            NativeLaterLessonCScreen(padding, lesson.number, onBack)

        else -> StemWebPageScreen(
            padding = padding,
            title = "Module ${lesson.number.toString().padStart(2, '0')} • ${lesson.title}",
            url = lesson.url,
            onBack = onBack
        )
    }
}

@Composable
private fun StemExperimentScreen(padding: PaddingValues, onBack: () -> Unit, onShop: () -> Unit) {
    var experiment by remember { mutableStateOf("led") }
    var ledVoltage by remember { mutableStateOf(5f) }
    var ledResistance by remember { mutableStateOf(300f) }
    var ledPower by remember { mutableStateOf(true) }
    var motorDuty by remember { mutableStateOf(60f) }
    var motorVoltage by remember { mutableStateOf(12f) }
    var motorPower by remember { mutableStateOf(true) }
    var sensorDistance by remember { mutableStateOf(30f) }
    var sensorTriggered by remember { mutableStateOf(false) }
    var quizAnswer by remember { mutableStateOf<String?>(null) }

    val ledCurrent = if (ledPower) ((ledVoltage - 2f).coerceAtLeast(0f) / ledResistance * 1000f) else 0f
    val motorRpm = if (motorPower) (3000f * (motorDuty / 100f) * (motorVoltage / 12f)).roundToInt() else 0
    val echoUs = (sensorDistance * 20000f / 343f).roundToInt()

    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { TextButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null); Text(" STEM learning") } }
        item {
            Text("Interactive STEM Lab", color = Brand.ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Change a control, observe the result and connect the model to the engineering principle.", color = Brand.muted, fontSize = 13.sp, lineHeight = 18.sp)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = experiment == "led", onClick = { experiment = "led" }, label = { Text("LED circuit") }, leadingIcon = { Icon(Icons.Default.Lightbulb, null) })
                FilterChip(selected = experiment == "motor", onClick = { experiment = "motor" }, label = { Text("DC motor") })
                FilterChip(selected = experiment == "sensor", onClick = { experiment = "sensor" }, label = { Text("Ultrasonic") })
            }
        }
        when (experiment) {
            "led" -> {
                item {
                    StemExperimentCard("01 • LED series circuit", "A simplified LED model uses a 2 V forward drop. The resistor limits current.") {
                        StemMetric("LED current", "${"%.1f".format(ledCurrent)} mA")
                        StemMetric("LED brightness", "${(ledCurrent / 20f * 100f).coerceIn(0f, 100f).roundToInt()}%")
                        StemMetric("LED state", if (ledCurrent > 0f) "ON" else "OFF")
                        StemSlider("Supply voltage", ledVoltage, 0f..12f, "${"%.1f".format(ledVoltage)} V") { ledVoltage = it }
                        StemSlider("Series resistance", ledResistance, 100f..1000f, "${ledResistance.roundToInt()} Ω") { ledResistance = it }
                        Button(onClick = { ledPower = !ledPower }, modifier = Modifier.fillMaxWidth()) { Text(if (ledPower) "Switch power off" else "Switch power on") }
                        Text(when { !ledPower -> "The switch is open, so no current flows."; ledVoltage <= 2f -> "The supply does not exceed the simplified LED forward voltage."; ledCurrent > 20f -> "Current is above 20 mA. Increase resistance to protect a typical indicator LED."; else -> "Using this simplified model, current is approximately (supply voltage − 2 V) ÷ resistance." }, color = Brand.muted, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }
            }
            "motor" -> {
                item {
                    StemExperimentCard("02 • DC motor and PWM", "This idealised model estimates average voltage and speed from PWM duty cycle.") {
                        StemMetric("PWM duty", "${if (motorPower) motorDuty.roundToInt() else 0}%")
                        StemMetric("Average voltage", "${"%.1f".format(if (motorPower) motorDuty / 100f * motorVoltage else 0f)} V")
                        StemMetric("Estimated speed", "$motorRpm RPM")
                        StemSlider("PWM duty cycle", motorDuty, 0f..100f, "${motorDuty.roundToInt()}%") { motorDuty = it }
                        StemSlider("Motor supply", motorVoltage, 3f..12f, "${motorVoltage.roundToInt()} V") { motorVoltage = it }
                        Button(onClick = { motorPower = !motorPower }, modifier = Modifier.fillMaxWidth()) { Text(if (motorPower) "Stop motor" else "Start motor") }
                        Text("PWM changes how long power is applied during each cycle. Real motor speed also depends on load, driver losses and motor characteristics.", color = Brand.muted, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }
            }
            else -> {
                item {
                    StemExperimentCard("03 • Ultrasonic distance", "Model an HC-SR04-style sensor using the round-trip travel time of sound.") {
                        StemMetric("Target distance", "${sensorDistance.roundToInt()} cm")
                        StemMetric("Echo time", "$echoUs µs")
                        StemMetric("Measurement", if (sensorTriggered) "Echo received" else "Ready")
                        StemSlider("Move target", sensorDistance, 2f..400f, "${sensorDistance.roundToInt()} cm") { sensorDistance = it; sensorTriggered = false }
                        Button(onClick = { sensorTriggered = true }, modifier = Modifier.fillMaxWidth()) { Text("Send ultrasonic pulse") }
                        Text(if (sensorTriggered) "Echo received in $echoUs µs. Distance is calculated from the sound's round trip." else "Move the target, then send a pulse to receive the modelled echo.", color = Brand.muted, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }
            }
        }
        item {
            StemExperimentCard("Quick knowledge check", "Why does an LED circuit need a series resistor?") {
                listOf("To limit current through the LED", "To increase the battery voltage", "To make the LED produce sound").forEachIndexed { index, answer ->
                    FilterChip(selected = quizAnswer == index.toString(), onClick = { quizAnswer = index.toString() }, label = { Text(answer, fontSize = 11.sp) }, modifier = Modifier.fillMaxWidth())
                }
                if (quizAnswer != null) Text(if (quizAnswer == "0") "Correct! The resistor limits current and helps protect the LED." else "Try again. Think about what happens to current when resistance changes.", color = if (quizAnswer == "0") Brand.teal else Brand.muted, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                TextButton(onClick = { quizAnswer = null }) { Icon(Icons.Default.Refresh, null); Text("Reset question") }
            }
        }
        item {
            Text("These are simplified educational models, not exact circuit or hardware simulations. Check component datasheets and follow safe low-voltage workshop practices when building a physical circuit.", color = Brand.muted, fontSize = 11.sp, lineHeight = 16.sp)
            TextButton(onClick = onShop) { Icon(Icons.Default.ShoppingBag, null); Text("Explore components and tools") }
        }
    }
}

@Composable
private fun StemExperimentCard(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Brand.surface)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(subtitle, color = Brand.muted, fontSize = 12.sp, lineHeight = 17.sp)
            content()
        }
    }
}

@Composable
private fun StemMetric(label: String, value: String) {
    Row(Modifier.fillMaxWidth().background(Brand.canvas, RoundedCornerShape(10.dp)).padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Brand.muted, fontSize = 12.sp)
        Text(value, color = Brand.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
private fun StemSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, valueLabel: String, onChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Brand.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(valueLabel, color = Brand.teal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

