package ng.eazylife.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/*
 * Native lesson content for Modules 02–05.
 * Explanations and practical guidance are adapted from the matching EazyLife
 * STEM lesson pages. Interactive models are simplified learning aids.
 */

private val componentIdentification = NativeLessonContent(
    moduleLabel = "MODULE 02",
    title = "Component Identification and Polarity",
    timeText = "About 35–45 minutes",
    learnHeading = "Know your components before connecting them",
    learnIntro = "Appearance is a clue, not a guarantee. Packages vary between manufacturers, so read markings and verify unfamiliar parts.",
    concepts = listOf(
        LessonConcept("Recognise common components", listOf(
            "A fixed resistor limits current and helps set voltages. Through-hole resistors often use coloured bands; surface-mount types may use printed codes.",
            "An LED is a light-emitting diode. It is polarised and normally needs a current-limiting resistor in a simple indicator circuit.",
            "An electrolytic capacitor stores electrical energy. Common aluminium electrolytic types are polarised; the sleeve stripe usually marks the negative lead.",
            "A diode allows conventional current more readily in one direction. The body band on many axial diodes marks the cathode.",
            "A potentiometer is a three-terminal adjustable resistor. Its centre terminal is the wiper and can act as a variable divider.",
            "A transistor can act as an electronic switch or amplifier. Identify the exact part number and pinout before wiring; pin order is not universal."
        )),
        LessonConcept("Read resistor colour bands", listOf(
            "For a four-band resistor, bands 1 and 2 are significant digits, band 3 is the multiplier and band 4 is tolerance.",
            "For a five-band resistor, bands 1–3 are significant digits, band 4 is the multiplier and band 5 is tolerance.",
            "Brown, black, red, gold represents 1 kΩ ±5% on a four-band resistor. Brown, black, black, brown, brown represents 1 kΩ ±1% on a five-band resistor."
        )),
        LessonConcept("Identify polarity carefully", listOf(
            "A new through-hole LED commonly has a longer anode lead and a shorter cathode lead. A flat package edge often marks the cathode.",
            "The stripe on many axial rectifier diodes marks the cathode. The sleeve stripe on many aluminium electrolytic capacitors marks the negative terminal.",
            "Do not rely on appearance alone. Check the part number and manufacturer's datasheet, especially for transistors and unfamiliar packages."
        ))
    ),
    callout = "Workshop habit: identify the part number, value, polarity and pinout before inserting a component. With power disconnected, use a multimeter to verify resistance or diode behaviour where appropriate.",
    glossary = listOf(
        LessonTerm("Polarity", "The positive and negative orientation required by a component or circuit."),
        LessonTerm("Anode", "The diode terminal through which conventional current enters when forward-biased."),
        LessonTerm("Cathode", "The diode terminal through which conventional current leaves when forward-biased."),
        LessonTerm("Wiper", "The moving middle contact of a potentiometer."),
        LessonTerm("Tolerance", "The permitted variation between a component's marked nominal value and its actual value.")
    ),
    experimentHeading = "Explore LED polarity",
    experimentIntro = "Change the connection and observe a simplified low-voltage LED model.",
    modelCaveat = "This model illustrates polarity only. It does not calculate current, forward voltage, resistor heating or device damage. Always use a suitable series resistor and check the LED datasheet.",
    experimentPrompts = listOf(
        "Select forward connection. What does the model predict?",
        "Reverse the LED. Why does the model show no normal conduction?",
        "Disconnect one lead. How is an open circuit different from reverse bias?"
    ),
    buildHeading = "Practise component inspection",
    buildIntro = "Use disconnected components and a multimeter. Do not power an unidentified part.",
    components = listOf("Assorted resistors", "One LED and one ordinary diode", "One electrolytic capacitor", "One potentiometer", "One transistor with a readable part number", "Digital multimeter with diode-test function"),
    safetyNote = "Disconnect all power before identifying, measuring or changing components. Never assume a transistor pin order or capacitor polarity from package shape alone.",
    wiringNote = "For diode testing, isolate the component from powered circuits. Follow the meter manual and check whether parallel paths could affect the reading.",
    observations = listOf(
        "A band on many axial diodes identifies the cathode.",
        "The sleeve stripe on many aluminium electrolytic capacitors identifies the negative terminal.",
        "A transistor's pinout must be checked against its exact part number.",
        "A resistor's tolerance describes an allowed range, not an extra resistance value."
    ),
    troubleshooting = listOf(
        LessonTrouble("Unclear resistor value", "Read the bands in the correct direction, identify the tolerance band and use a resistor colour-code calculator when needed."),
        LessonTrouble("Diode test gives an unexpected reading", "Check probe orientation, isolate one lead if parallel paths exist, and consult the meter manual and component datasheet."),
        LessonTrouble("Transistor terminals are uncertain", "Stop before wiring. Search the exact part number in its manufacturer's datasheet; pin order is not universal.")
    ),
    quiz = LessonQuiz(
        "Component and polarity challenge",
        "Check the markings before moving to the workbench.",
        "Which marking commonly identifies the cathode on an axial diode?",
        listOf("A dot at the centre of the body", "A band around one end of the body", "The longest lead"),
        1,
        "Correct. The band commonly marks the cathode on an axial diode.",
        "Not quite. A band around one end commonly identifies the cathode."
    )
)

private val voltageCurrentResistance = NativeLessonContent(
    moduleLabel = "MODULE 03",
    title = "Voltage, Current and Resistance",
    timeText = "About 45–60 minutes",
    learnHeading = "Understand the three electrical quantities",
    learnIntro = "Voltage, current and resistance describe different aspects of electrical behaviour. They are related, but they are not interchangeable.",
    concepts = listOf(
        LessonConcept("Voltage — volts (V)", listOf(
            "Voltage is the electric potential difference between two points. It describes the energy transferred per unit of charge between those points.",
            "Voltage is measured in volts and is represented by the symbol V."
        )),
        LessonConcept("Current — amperes (A)", listOf(
            "Current is the rate at which electric charge passes a point in a circuit. One ampere is one coulomb of charge per second.",
            "Current is measured in amperes and is represented by I."
        )),
        LessonConcept("Resistance — ohms (Ω)", listOf(
            "Resistance describes how strongly a component opposes current. Its effect depends on the component, its operating condition and the applied voltage.",
            "Resistance is measured in ohms and is represented by R."
        )),
        LessonConcept("Use Ohm's law", listOf(
            "For an ideal resistor, V = I × R. Rearranging gives I = V ÷ R and R = V ÷ I.",
            "In a series circuit, the same current flows through each component and supply voltage is shared. In a parallel circuit, each branch has the same voltage and branch currents add."
        )),
        LessonConcept("Measure with a multimeter", listOf(
            "Measure voltage in parallel across the two points of interest. Measure current in series so the circuit current passes through the meter.",
            "Measure resistance only on an unpowered circuit. Stored energy in capacitors must be safely discharged before testing."
        ))
    ),
    callout = "Never place a multimeter in current mode directly across a battery or supply. This can create a short circuit and damage the meter, leads or source.",
    glossary = listOf(
        LessonTerm("Potential difference", "The difference in electric potential between two points, measured in volts."),
        LessonTerm("Ampere", "The SI unit of electric current; one ampere equals one coulomb per second."),
        LessonTerm("Ohm's law", "The relationship V = I × R for an ideal resistor."),
        LessonTerm("Series circuit", "A connection with one path for current."),
        LessonTerm("Parallel circuit", "A connection with multiple branches sharing the same two nodes.")
    ),
    experimentHeading = "Ohm's law workbench",
    experimentIntro = "Change the supply voltage and resistance. The model calculates the ideal current through a resistor.",
    modelCaveat = "This is an ideal resistor calculation. Real circuits may differ because of component tolerance, temperature, source internal resistance, wiring and measurement effects.",
    experimentPrompts = listOf(
        "Set 9 V and 1 kΩ. What current does the model calculate?",
        "Keep voltage fixed and double resistance. What happens to current?",
        "Keep resistance fixed and increase voltage. How does current change?"
    ),
    buildHeading = "Build and measure a resistor circuit",
    buildIntro = "Use a current-limited, low-voltage DC supply and compare calculated values with real measurements.",
    components = listOf("Regulated 5 V DC supply or suitable USB-powered source", "One 1 kΩ resistor, preferably ¼ W or higher", "One 2.2 kΩ resistor, preferably ¼ W or higher", "Breadboard and jumper wires", "Digital multimeter with intact probes"),
    safetyNote = "Do not connect this activity to mains electricity. Switch off the supply before changing a series circuit to a parallel arrangement or moving the meter leads.",
    wiring = listOf(
        LessonWire("5 V supply positive", "1 kΩ resistor"),
        LessonWire("Other end of 1 kΩ resistor", "2.2 kΩ resistor"),
        LessonWire("Other end of 2.2 kΩ resistor", "Supply GND"),
        LessonWire("Voltage measurement", "Place meter probes across the component being measured"),
        LessonWire("Current measurement", "Open the circuit and insert the meter in series using the correct current socket")
    ),
    observations = listOf(
        "The ideal total series resistance is 3.2 kΩ.",
        "At 5 V, the ideal series current is approximately 1.56 mA.",
        "The ideal voltage drops are approximately 1.56 V across 1 kΩ and 3.44 V across 2.2 kΩ.",
        "Actual readings vary with resistor tolerance, supply accuracy, meter accuracy and connection resistance."
    ),
    troubleshooting = listOf(
        LessonTrouble("Current is zero", "Look for an open connection, disconnected supply, a component lead in the wrong breadboard row, or a meter that is not inserted in series."),
        LessonTrouble("Current is higher than expected", "Check for a resistor value that is too low, an unintended parallel path, a wiring short or an incorrect supply voltage. Switch off before changing connections."),
        LessonTrouble("Voltage across a component is unexpected", "Verify the measurement points, resistor values, supply voltage and whether other components or loads share the same nodes."),
        LessonTrouble("Resistance reading keeps changing", "Disconnect power, discharge capacitors safely and consider whether the resistor is still connected to parallel paths.")
    ),
    quiz = LessonQuiz(
        "Check your understanding",
        "Apply Ohm's law to a simple resistor.",
        "A 12 V supply is connected across a 6 Ω resistor. What current flows in the ideal model?",
        listOf("0.5 A", "2 A", "72 A"),
        1,
        "Correct. I = V ÷ R = 12 ÷ 6 = 2 A.",
        "Try again. Divide the voltage by the resistance: I = V ÷ R."
    )
)

private val practicalResistors = NativeLessonContent(
    moduleLabel = "MODULE 04",
    title = "Resistors in Practical Circuits",
    timeText = "About 45–60 minutes",
    learnHeading = "One component, many jobs",
    learnIntro = "A resistor does not simply reduce voltage. Its role depends on where it is connected and what the circuit needs.",
    concepts = listOf(
        LessonConcept("Limit current", listOf(
            "In series with an LED, a resistor helps set current and protects the LED from excessive current under the intended operating conditions."
        )),
        LessonConcept("Divide voltage", listOf(
            "Two resistors can create a lower voltage at their junction. A connected load changes the divider ratio, so loading matters.",
            "A divider may be suitable for a high-impedance signal input, but it is usually a poor substitute for a regulated power supply."
        )),
        LessonConcept("Set logic states and operating points", listOf(
            "Pull-up and pull-down resistors give an input a defined default HIGH or LOW state when a switch or open-collector output is not actively driving it.",
            "Resistors can establish bias currents and voltages for transistor stages. Values depend on the device, topology and required operating point."
        )),
        LessonConcept("Understand resistor power", listOf(
            "Power can be calculated using P = V × I, P = I² × R or P = V² ÷ R. Electrical energy is converted mainly into heat.",
            "Choose a rating with suitable margin. Consider ambient temperature, ventilation, enclosure, pulse conditions and the manufacturer's derating curve."
        )),
        LessonConcept("Combine resistors", listOf(
            "In series, Rtotal = R1 + R2. In parallel, 1/Rtotal = 1/R1 + 1/R2 for two resistors.",
            "A potentiometer has a resistive track and a movable wiper. It can be used as an adjustable voltage divider or as a variable resistance using two terminals."
        ))
    ),
    callout = "A resistor is not a voltage regulator. A divider's output changes when a load draws current. Use a suitable regulator or driver when a load needs a stable supply.",
    glossary = listOf(
        LessonTerm("Current limiting", "Using resistance or a driver circuit to keep current within an intended range."),
        LessonTerm("Voltage divider", "Two or more resistors arranged to provide a fraction of an input voltage."),
        LessonTerm("Pull-up resistor", "A resistor that gives a signal a default HIGH logic state."),
        LessonTerm("Power rating", "The power a component can dissipate under specified conditions."),
        LessonTerm("Derating", "Reducing the permitted operating level to maintain safe margin under real conditions.")
    ),
    experimentHeading = "Choose a series resistor for an LED",
    experimentIntro = "Adjust supply voltage, LED forward voltage and target current. The model estimates resistance and resistor power.",
    modelCaveat = "This is an ideal calculation. Confirm the LED's permitted current and forward-voltage range in its datasheet, then check actual current and resistor dissipation in the real circuit.",
    experimentPrompts = listOf(
        "Use a 5 V supply, 2 V LED and 10 mA target. What resistance is calculated?",
        "Increase the target current. What happens to the required resistance?",
        "Why should the selected resistor's power rating be higher than the calculated dissipation?"
    ),
    buildHeading = "Build a current-limited LED circuit",
    buildIntro = "Use a low-voltage DC source and compare the calculated current with a real measurement.",
    components = listOf("Regulated 5 V DC supply or current-limited bench supply", "One standard LED with known forward-voltage information", "One 330 Ω resistor, preferably ¼ W or higher", "Breadboard and jumper wires", "Digital multimeter with intact probes"),
    safetyNote = "Never connect this activity to mains electricity. Use a low-voltage, current-limited supply. Disconnect power before troubleshooting or changing wiring.",
    wiring = listOf(
        LessonWire("5 V supply positive", "LED anode (+)"),
        LessonWire("LED cathode (−)", "330 Ω series resistor"),
        LessonWire("Other end of resistor", "Supply GND")
    ),
    wiringNote = "Measure the voltage across the resistor in DC voltage mode. Calculate current as measured resistor voltage divided by 330 Ω. Do not put the meter in current mode directly across the supply.",
    observations = listOf(
        "For a 5 V supply, assumed 2 V LED drop and 330 Ω resistor, ideal current is about 9.1 mA.",
        "The actual LED forward voltage depends on its type, current and temperature.",
        "A divider load can reduce the output voltage; a regulator is more suitable when a stable supply is required."
    ),
    troubleshooting = listOf(
        LessonTrouble("LED connected without current limiting", "Disconnect power. Add a correctly selected series resistor or suitable LED driver before testing again."),
        LessonTrouble("Resistor becomes unexpectedly hot", "Check the supply voltage, resistance, current and power rating. Allow suitable thermal margin and follow the manufacturer's derating guidance."),
        LessonTrouble("Divider output is lower than expected", "Check whether the load resistance is comparable to or smaller than the lower divider resistor."),
        LessonTrouble("Digital input behaves unpredictably", "Check whether a suitable pull-up or pull-down resistor is needed to provide a defined logic state.")
    ),
    quiz = LessonQuiz(
        "Resistor application check",
        "Think about what a resistor does in a practical circuit.",
        "Why is a series resistor normally used with a basic indicator LED?",
        listOf("To limit current through the LED", "To increase the supply voltage", "To make the LED store energy"),
        0,
        "Correct. The resistor helps set and limit current through the LED.",
        "Not quite. The resistor's job in this circuit is to limit current."
    )
)

private val diodeLesson = NativeLessonContent(
    moduleLabel = "MODULE 05",
    title = "Diodes and LED Circuits",
    timeText = "About 50–60 minutes",
    learnHeading = "A semiconductor component with a preferred direction",
    learnIntro = "A PN-junction diode has two terminals, the anode and cathode. Its behaviour depends on the polarity applied across the junction.",
    concepts = listOf(
        LessonConcept("Understand the PN junction", listOf(
            "A semiconductor diode is formed from P-type and N-type regions. Conventional current can flow from anode to cathode when the diode is sufficiently forward-biased.",
            "The band on many axial diodes marks the cathode. Confirm the actual part marking and datasheet."
        )),
        LessonConcept("Forward bias and reverse bias", listOf(
            "In forward bias, the anode is at a higher potential than the cathode. Once sufficiently forward-biased, current can flow.",
            "A silicon diode may have a forward drop around 0.6–0.7 V at some operating currents, but this is not a fixed universal value.",
            "In reverse bias, the cathode is at a higher potential. The diode blocks most current apart from leakage. Exceeding its reverse-voltage rating can cause breakdown and damage."
        )),
        LessonConcept("LEDs and current limiting", listOf(
            "An LED is a diode that emits light when forward-biased. Different colours and technologies have different forward-voltage characteristics.",
            "The LED itself does not reliably limit its current. For a simple series circuit, R = (Vs − Vf) ÷ I.",
            "For example, a 5 V supply, 2 V LED and 10 mA target gives 300 Ω. A nearby 330 Ω standard value gives approximately 9.1 mA under these assumptions."
        )),
        LessonConcept("Rectification and protection", listOf(
            "A half-wave rectifier passes one half-cycle of an AC input. A bridge rectifier uses four diodes to keep load current in the same direction on both half-cycles.",
            "A filter capacitor can smooth rectified output, but the result is not automatically a regulated DC supply.",
            "A flyback diode across a DC relay or motor coil provides a path for coil current when the switch opens. A Zener diode can provide a reference or limited shunt regulation when correctly designed."
        )),
        LessonConcept("Select a diode using its datasheet", listOf(
            "Check forward current, repetitive peak reverse voltage, forward voltage, surge current, power dissipation and reverse recovery time where relevant.",
            "Do not select a diode by package appearance or one headline rating alone."
        ))
    ),
    callout = "Safety boundary: this lesson does not provide a mains rectifier construction activity. Mains rectifiers and non-isolated supplies can expose lethal voltage and stored energy. Study rectification with isolated, current-limited extra-low-voltage equipment under suitable supervision.",
    glossary = listOf(
        LessonTerm("Forward bias", "A connection that places the anode at a higher potential than the cathode."),
        LessonTerm("Reverse bias", "A connection that places the cathode at a higher potential than the anode."),
        LessonTerm("Forward voltage", "The voltage drop across a conducting diode at a stated current and temperature."),
        LessonTerm("Rectification", "Conversion of alternating input into a unidirectional, pulsating output."),
        LessonTerm("Flyback diode", "A diode connected across an inductive DC load to provide a path for current when switching off.")
    ),
    experimentHeading = "Explore a diode's direction",
    experimentIntro = "Change the diode connection and supply voltage to estimate current through a simple series circuit.",
    modelCaveat = "This behavioural model assumes a constant 0.7 V forward drop and zero reverse current. Real diode behaviour depends on current, temperature and device construction.",
    experimentPrompts = listOf(
        "Select forward bias. Increase the supply voltage and observe the estimated current.",
        "Select reverse bias. Why does the model show no normal conduction?",
        "Compare the effect of increasing series resistance with increasing supply voltage."
    ),
    buildHeading = "Test a diode safely",
    buildIntro = "Use a standalone diode and a digital multimeter with a diode-test function.",
    components = listOf("One known silicon diode or LED", "Digital multimeter with diode-test function", "Component datasheet or part number"),
    safetyNote = "Disconnect the diode from any powered circuit. Never use diode-test mode on a live circuit. Do not test unknown high-voltage assemblies or capacitors that may retain charge.",
    wiring = listOf(
        LessonWire("Red multimeter probe", "Diode anode"),
        LessonWire("Black multimeter probe", "Diode cathode"),
        LessonWire("Reverse test", "Swap probes and compare the displayed result")
    ),
    wiringNote = "If the diode is installed in a circuit, isolate at least one lead when parallel paths could affect the reading. Follow the meter manual.",
    observations = listOf(
        "A silicon diode commonly shows a forward reading broadly around 0.5–0.8 V, depending on current, temperature and device.",
        "A Schottky diode often shows a lower forward reading.",
        "An LED may have a higher forward voltage; some meters may not provide enough test voltage to make it glow.",
        "A conventional diode should normally show open circuit or an out-of-range indication when the probes are reversed."
    ),
    troubleshooting = listOf(
        LessonTrouble("No forward reading", "Check probe orientation, meter mode, component contact and whether the meter can provide enough test voltage for the device."),
        LessonTrouble("Unexpected reading in both directions", "Isolate one lead to remove parallel circuit paths and compare the result with the datasheet."),
        LessonTrouble("LED does not glow during diode test", "Some multimeters do not provide enough test voltage for certain LEDs. A missing glow does not by itself prove the LED is faulty.")
    ),
    quiz = LessonQuiz(
        "Check your diode understanding",
        "Apply polarity and current-limiting principles.",
        "Why is a resistor normally used in series with a basic LED circuit?",
        listOf("To limit current through the LED", "To reverse the LED polarity", "To make the LED operate as a battery"),
        0,
        "Correct. The series resistor helps limit current through the LED.",
        "Try again. The LED needs a suitable current-limiting method."
    )
)

@Composable
internal fun NativeFoundationLessonScreen(
    padding: PaddingValues,
    lessonNumber: Int,
    onBack: () -> Unit
) {
    when (lessonNumber) {
        2 -> NativeLessonScreen(padding, componentIdentification, onBack) { ComponentPolarityExperiment() }
        3 -> NativeLessonScreen(padding, voltageCurrentResistance, onBack) { OhmsLawExperiment() }
        4 -> NativeLessonScreen(padding, practicalResistors, onBack) { LedResistorExperiment() }
        5 -> NativeLessonScreen(padding, diodeLesson, onBack) { DiodeExperiment() }
    }
}

@Composable
private fun ColumnScope.ComponentPolarityExperiment() {
    var connection by remember { mutableStateOf("Forward") }
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        listOf("Forward", "Reverse", "Open").forEach { option ->
            FilterChip(selected = connection == option, onClick = { connection = option }, label = { Text(option) })
        }
    }
    Text(
        when (connection) {
            "Forward" -> "LED forward-biased: current can flow in a correctly designed low-voltage circuit, so the LED can emit light."
            "Reverse" -> "LED reverse-biased: normal current is blocked. Do not apply a voltage that exceeds the LED's reverse rating."
            else -> "Open circuit: one lead is disconnected, so there is no complete path for current."
        },
        color = ToolInk, fontSize = 13.sp, lineHeight = 19.sp
    )
}

@Composable
private fun ColumnScope.OhmsLawExperiment() {
    var voltage by remember { mutableStateOf(9f) }
    var resistance by remember { mutableStateOf(1000f) }
    val currentMa = voltage / resistance * 1000f
    Text("Supply voltage: ${voltage.roundToInt()} V", color = ToolInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    Slider(value = voltage, onValueChange = { voltage = it }, valueRange = 1f..12f)
    Text("Resistance: ${resistance.roundToInt()} Ω", color = ToolInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    Slider(value = resistance, onValueChange = { resistance = it }, valueRange = 100f..5000f)
    ResultRow("Calculated current" to "${"%.2f".format(currentMa)} mA", "Power" to "${"%.3f".format(voltage * voltage / resistance)} W")
    HintText("I = V ÷ R. This is an ideal resistor model; real components and supplies have tolerances and operating limits.")
}

@Composable
private fun ColumnScope.LedResistorExperiment() {
    var supply by remember { mutableStateOf(5f) }
    var forward by remember { mutableStateOf(2f) }
    var targetMa by remember { mutableStateOf(10f) }
    val headroom = (supply - forward).coerceAtLeast(0f)
    val resistance = if (targetMa > 0f) headroom / (targetMa / 1000f) else 0f
    val power = (targetMa / 1000f) * headroom
    Text("Supply voltage: ${"%.1f".format(supply)} V", color = ToolInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    Slider(value = supply, onValueChange = { supply = it }, valueRange = 3f..12f)
    Text("LED forward voltage: ${"%.1f".format(forward)} V", color = ToolInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    Slider(value = forward, onValueChange = { forward = it }, valueRange = 1.2f..3.6f)
    Text("Target current: ${targetMa.roundToInt()} mA", color = ToolInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    Slider(value = targetMa, onValueChange = { targetMa = it }, valueRange = 2f..20f)
    ResultRow("Calculated resistance" to if (resistance > 0f) "${resistance.roundToInt()} Ω" else "Not possible", "Resistor power" to "${"%.3f".format(power)} W")
    HintText(if (supply <= forward) "The supply must be higher than the assumed LED forward voltage." else "Choose a standard resistor value at or above the calculated resistance and verify current and power against the component datasheets.")
}

@Composable
private fun ColumnScope.DiodeExperiment() {
    var connection by remember { mutableStateOf("Forward") }
    var supply by remember { mutableStateOf(5f) }
    var resistance by remember { mutableStateOf(1000f) }
    val currentMa = if (connection == "Forward") ((supply - 0.7f).coerceAtLeast(0f) / resistance) * 1000f else 0f
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        listOf("Forward", "Reverse", "Open").forEach { option ->
            FilterChip(selected = connection == option, onClick = { connection = option }, label = { Text(option) })
        }
    }
    Text("Supply voltage: ${"%.1f".format(supply)} V", color = ToolInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    Slider(value = supply, onValueChange = { supply = it }, valueRange = 0f..12f)
    Text("Series resistance: ${resistance.roundToInt()} Ω", color = ToolInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    Slider(value = resistance, onValueChange = { resistance = it }, valueRange = 100f..5000f)
    ResultRow("Estimated current" to "${"%.2f".format(currentMa)} mA", "Model state" to if (currentMa > 0f) "Conducting" else "Blocking")
    HintText("The model assumes a constant 0.7 V forward drop and zero reverse current. It is not a precision semiconductor simulation.")
}
