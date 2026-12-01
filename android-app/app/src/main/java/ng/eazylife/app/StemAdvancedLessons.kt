package ng.eazylife.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.exp
import kotlin.math.roundToInt

/*
 * Native lessons 06–10. The learning content follows the corresponding EazyLife
 * lesson pages. The interactive models are intentionally idealised teaching aids.
 */

private val capacitorLesson = NativeLessonContent(
    moduleLabel = "MODULE 06", title = "Capacitors and Energy Storage", timeText = "About 50–60 minutes",
    learnHeading = "Store charge, then release energy",
    learnIntro = "A capacitor has two conductive plates separated by an insulating dielectric. Applied voltage separates charge and stores energy in an electric field.",
    concepts = listOf(
        LessonConcept("Capacitance, charge and energy", listOf(
            "Capacitance describes charge stored per volt. Q = C × V, where charge is in coulombs, capacitance in farads and voltage in volts.",
            "Stored energy is E = ½CV². A capacitor stores a finite amount of energy; it is not an unlimited source.",
            "Practical values are often stated in µF, nF or pF. 1 µF = 1,000 nF and 1 nF = 1,000 pF."
        )),
        LessonConcept("Types and polarity", listOf(
            "Ceramic and film capacitors are commonly non-polarised. Aluminium electrolytic and tantalum capacitors are commonly polarised.",
            "The stripe on many aluminium electrolytic cans marks the negative terminal. Always confirm the actual markings and datasheet; package conventions are not universal.",
            "Check capacitance, tolerance, voltage rating, ESR, ripple-current rating, temperature range and expected life."
        )),
        LessonConcept("RC timing and filtering", listOf(
            "For a simple series RC circuit, the time constant is τ = R × C. At one τ, a charging capacitor reaches about 63.2% of its final voltage.",
            "During discharge, voltage falls to about 36.8% of its starting value after one τ. After five τ, the transition is usually practically complete.",
            "Capacitors are used for timing, smoothing, decoupling, bypassing and AC coupling. Their effect depends on frequency and circuit impedance."
        )),
        LessonConcept("Capacitors in combinations", listOf(
            "In parallel, capacitances add: Ceq = C1 + C2. Each ideal capacitor has the same voltage.",
            "For two ideal capacitors in series, Ceq = (C1 × C2) ÷ (C1 + C2). The voltage is shared, but real polarised capacitors may need balancing design."
        ))
    ),
    callout = "A disconnected capacitor may still hold charge. Isolate the supply, discharge through a suitable resistor and verify near-zero voltage with a meter. Never short capacitor terminals with a wire or screwdriver.",
    glossary = listOf(
        LessonTerm("Dielectric", "The insulating material between capacitor plates."),
        LessonTerm("Capacitance", "Charge stored per volt, measured in farads."),
        LessonTerm("ESR", "Equivalent series resistance; it contributes to loss and heating."),
        LessonTerm("Time constant", "For a simple RC circuit, τ = R × C."),
        LessonTerm("Ripple current", "Alternating current through a capacitor, important in power filtering.")
    ),
    experimentHeading = "RC charge and discharge workbench",
    experimentIntro = "Adjust resistance, capacitance and elapsed time. Watch the ideal capacitor voltage change.",
    modelCaveat = "Ideal model only: it ignores leakage, ESR, dielectric absorption, source resistance and measurement loading. It is not a physical circuit simulator.",
    experimentPrompts = listOf("Set R = 10 kΩ and C = 100 µF. What is the time constant?", "At one time constant, what percentage of the supply voltage has the capacitor reached?", "Why must a real capacitor be discharged safely before handling?"),
    buildHeading = "Observe a low-voltage RC circuit",
    buildIntro = "Use a known, undamaged capacitor with an isolated extra-low-voltage source.",
    components = listOf("Known 100 µF electrolytic capacitor rated at least 10 V", "10 kΩ resistor, ¼ W or higher", "5 V current-limited DC source", "Digital multimeter with DC voltage mode", "Breadboard and jumper wires"),
    safetyNote = "Check polarity and voltage rating. Disconnect the supply before changing wiring. Discharge through the resistor, then verify near-zero voltage. Do not use unknown, damaged or high-energy capacitors.",
    wiring = listOf(LessonWire("5 V positive", "10 kΩ resistor, then capacitor positive"), LessonWire("Capacitor negative", "Supply GND"), LessonWire("Voltmeter", "Across the capacitor, positive probe to positive terminal")),
    wiringNote = "Record capacitor voltage at regular intervals after connecting and disconnecting the supply. Compare the trend with τ = RC.",
    observations = listOf("With 10 kΩ and 100 µF, τ is 1 second.", "At 1τ during charging, the ideal voltage is about 63.2% of 5 V.", "At 1τ during discharge, the ideal voltage is about 36.8% of its initial value.", "Real readings vary with tolerance, leakage and meter loading."),
    troubleshooting = listOf(LessonTrouble("Voltage does not rise", "Check the supply, resistor path, capacitor polarity and breadboard connections."), LessonTrouble("Capacitor becomes warm or bulges", "Disconnect immediately. Check polarity and voltage rating; do not reuse a damaged capacitor."), LessonTrouble("Timing differs from the model", "Check actual R and C values, meter loading, leakage and timing measurement accuracy.")),
    quiz = LessonQuiz("Capacitor knowledge check", "Apply the RC time-constant rule.", "At one time constant, an ideal charging capacitor reaches approximately:", listOf("36.8% of final voltage", "63.2% of final voltage", "100% of final voltage"), 1, "Correct. A charging capacitor reaches about 63.2% after one τ.", "Not quite. At one τ, charging reaches about 63.2%; discharging falls to about 36.8%.")
)

private val inductorLesson = NativeLessonContent(
    moduleLabel = "MODULE 07", title = "Inductors and Magnetic Fields", timeText = "About 50–60 minutes",
    learnHeading = "A coil turns current into a magnetic field",
    learnIntro = "Current through a conductor creates a magnetic field. Winding the conductor into a coil makes the fields reinforce, and a magnetic core can concentrate the field.",
    concepts = listOf(
        LessonConcept("Inductance and Lenz's law", listOf(
            "Inductance is measured in henries (H). A changing current induces a voltage that opposes the change: v = L × di/dt.",
            "Current through an ideal inductor cannot jump instantly. Under steady DC conditions an ideal inductor behaves like a short, while a real coil retains winding resistance.",
            "Stored magnetic energy is E = ½LI². Doubling current stores four times the energy if inductance remains constant."
        )),
        LessonConcept("RL time constant", listOf(
            "For a simple series RL circuit, τ = L/R. After one τ, current reaches about 63.2% of its final value.",
            "Increasing L makes current change more slowly. Increasing R shortens τ and also reduces final current for a fixed supply.",
            "When a coil is switched off, it tries to keep current flowing. The voltage can rise sharply unless a suitable clamp or flyback path is provided."
        )),
        LessonConcept("Inductor types and selection", listOf(
            "Air-core inductors are common in RF circuits; ferrite-core parts are common in high-frequency supplies; iron-core parts are used in many power applications.",
            "Check inductance, tolerance, saturation current, RMS current, DC resistance, core material, frequency and temperature rise.",
            "Inductors are used in filters, chokes, converters, relays, solenoids and motors."
        ))
    ),
    callout = "Never casually disconnect an energised coil without a suitable flyback or clamp path. A switching transient can damage electronics and instruments.",
    glossary = listOf(LessonTerm("Inductance", "A property that relates changing current to induced voltage."), LessonTerm("Lenz's law", "The induced effect opposes the change that produced it."), LessonTerm("Saturation", "A magnetic-core condition where inductance can fall as current rises."), LessonTerm("Flyback diode", "A diode providing a recirculation path for current when a DC coil is switched off.")),
    experimentHeading = "RL current-rise workbench",
    experimentIntro = "Change supply voltage, resistance, inductance and elapsed time to estimate coil current.",
    modelCaveat = "Ideal series RL model. It does not model core saturation, winding resistance separately, parasitic capacitance, switching-device behaviour or temperature.",
    experimentPrompts = listOf("Set L = 100 mH and R = 100 Ω. Calculate τ.", "At one τ, what fraction of final current has been reached?", "Why is a flyback path important when switching a relay or motor coil?"),
    buildHeading = "Investigate a protected low-voltage RL circuit",
    buildIntro = "Use a ready-made inductor, current-limiting resistor and a flyback diode.",
    components = listOf("5 V isolated current-limited DC supply", "100 Ω, 0.5 W resistor", "100 mH to 1 H inductor rated for at least 50 mA", "1N400x rectifier diode or suitable equivalent", "Switch, multimeter and breadboard"),
    safetyNote = "Keep the activity at extra-low voltage. Confirm diode orientation before powering. Do not remove the flyback diode during switching tests. Stop if any component becomes warm.",
    wiring = listOf(LessonWire("Supply positive", "100 Ω resistor then inductor then switch to GND"), LessonWire("Flyback diode", "Across the series load: cathode/banded end to supply positive, anode to switched low side"), LessonWire("Voltmeter", "Across the 100 Ω resistor to estimate current using I = V/100 Ω")),
    wiringNote = "With the switch closed, measure the resistor voltage and estimate current. Open the switch and observe the current decay through the diode path.",
    observations = listOf("Current rises gradually after switch-on.", "At 1τ, current is about 63.2% of its final ideal value.", "The flyback diode gives stored magnetic energy a controlled path after switch-off."),
    troubleshooting = listOf(LessonTrouble("No current", "Check supply, series wiring, switch and inductor continuity."), LessonTrouble("Unexpected switching spike", "Disconnect power and check flyback diode placement and polarity."), LessonTrouble("Inductor heats up", "Check current rating, resistance, duty cycle and core saturation.")),
    quiz = LessonQuiz("Inductor knowledge check", "Think about a series RL circuit.", "For a simple RL circuit, the time constant is:", listOf("R × L", "L ÷ R", "R ÷ L"), 1, "Correct. τ = L/R, with L in henries and R in ohms.", "Not quite. The RL time constant is inductance divided by resistance.")
)

private val transistorLesson = NativeLessonContent(
    moduleLabel = "MODULE 08", title = "Transistors and Electronic Switching", timeText = "About 55–65 minutes",
    learnHeading = "A small control signal can switch a larger load current",
    learnIntro = "A microcontroller pin is a control signal, not a power supply for motors, lamps or relay coils. A transistor lets the controller command a load powered from a suitable separate source.",
    concepts = listOf(
        LessonConcept("BJT switching", listOf(
            "An NPN BJT has base, collector and emitter terminals. Base current controls collector current.",
            "Cutoff is the off state, the active region is used for amplification, and saturation is the fully-on switching state.",
            "A base resistor limits drive current. Do not assume small-signal current gain is a guaranteed saturation design ratio."
        )),
        LessonConcept("MOSFET switching", listOf(
            "A MOSFET uses gate-to-source voltage to control the drain-to-source channel. A logic-level N-channel MOSFET can be driven by a microcontroller when its datasheet specifies suitable on-resistance at the actual gate voltage.",
            "Gate threshold voltage is not the fully-on voltage. Check RDS(on), voltage/current ratings, gate charge, thermal limits and safe operating area.",
            "A gate pull-down keeps the MOSFET off while the controller starts or is disconnected."
        )),
        LessonConcept("Protect the load and controller", listOf(
            "Use a suitable driver for motors, relays and other inductive loads. A flyback diode is commonly placed directly across a DC coil or motor with correct polarity.",
            "Join grounds when the control and load supplies require a shared reference. Keep motor current out of microcontroller signal wiring.",
            "A motor's stall current can be several times its running current. Select the transistor, diode, wiring and supply for the real load."
        ))
    ),
    callout = "Never power a motor or relay coil directly from an Arduino I/O pin. Confirm the exact transistor pinout and ratings from its datasheet before wiring.",
    glossary = listOf(LessonTerm("BJT", "A bipolar transistor controlled by base current."), LessonTerm("MOSFET", "A field-effect transistor controlled by gate-to-source voltage."), LessonTerm("Cutoff", "The transistor's off state."), LessonTerm("Saturation", "The BJT's fully-on switching region."), LessonTerm("Flyback", "The voltage transient produced when inductive current is interrupted.")),
    experimentHeading = "Transistor switch simulator",
    experimentIntro = "Choose a BJT or MOSFET model and change the control signal and load demand.",
    modelCaveat = "This is a logic-level teaching model, not a transistor SPICE simulation. It does not calculate device temperature, switching loss, safe operating area or exact current gain.",
    experimentPrompts = listOf("Turn the control signal off. What happens to the load?", "Increase the requested load current. Why must you check the transistor rating?", "Why is a flyback diode used with a DC motor or relay?"),
    buildHeading = "Build a protected low-voltage MOSFET load switch",
    buildIntro = "Use a small DC motor and a logic-level N-channel MOSFET with verified ratings.",
    components = listOf("Arduino Uno/Nano or 5 V logic source", "Logic-level N-channel MOSFET specified at your gate voltage", "100 Ω gate resistor and 10 kΩ gate pull-down", "Small DC motor with suitable separate supply", "Flyback diode rated for the motor current", "100 nF supply bypass capacitor"),
    safetyNote = "Use a current-limited low-voltage supply. Keep the shaft clear. Never stall the motor by hand or power it from an Arduino 5 V pin/USB unless explicitly rated for its current.",
    wiring = listOf(LessonWire("Arduino PWM pin", "Through 100 Ω to MOSFET gate"), LessonWire("Gate pull-down", "10 kΩ from gate to source/GND"), LessonWire("MOSFET source", "Motor supply negative and Arduino GND"), LessonWire("Motor", "Between motor supply positive and MOSFET drain"), LessonWire("Flyback diode", "Across motor: cathode/banded end to motor positive, anode to drain")),
    wiringNote = "Identify gate, drain and source from the exact part datasheet. Start with a low PWM command and a suitable current limit.",
    observations = listOf("Control LOW should switch the load off.", "A higher PWM duty cycle generally increases average motor power, but speed is not necessarily proportional.", "The flyback diode protects the switching device from the inductive transient."),
    troubleshooting = listOf(LessonTrouble("Motor runs while controller starts", "Check that the gate pull-down is installed and the MOSFET source shares the intended reference."), LessonTrouble("MOSFET becomes hot", "Check logic-level RDS(on), motor stall current, switching frequency and heat sinking."), LessonTrouble("Controller resets", "Separate motor current paths, improve supply decoupling and check grounding.")),
    quiz = LessonQuiz("Transistor switching check", "Choose the safest design principle.", "Why should a motor not be powered directly from an Arduino output pin?", listOf("The pin is a low-current control output", "The pin always outputs AC", "The pin cannot produce a logic HIGH"), 0, "Correct. Use a properly rated driver and separate motor supply.", "Not quite. An I/O pin is a low-current control output, not a motor power source.")
)

private val opAmpLesson = NativeLessonContent(
    moduleLabel = "MODULE 09", title = "Operational Amplifiers and Basic Analog Circuits", timeText = "About 55–65 minutes",
    learnHeading = "Use feedback to control amplifier behaviour",
    learnIntro = "An operational amplifier has high-impedance inverting and non-inverting inputs and an output. Its behaviour depends on supply limits and the feedback network.",
    concepts = listOf(
        LessonConcept("Inputs, output and feedback", listOf(
            "The non-inverting input is marked + and the inverting input −. The output responds to the difference between the input voltages.",
            "Open-loop gain is very high. Negative feedback can establish a predictable closed-loop gain while the output remains within its operating limits.",
            "The virtual-short approximation means the input voltages are nearly equal in a functioning negative-feedback amplifier; the inputs are not physically connected."
        )),
        LessonConcept("Common configurations", listOf(
            "Inverting amplifier: Av = −Rf/Rin. Non-inverting amplifier: Av = 1 + (Rf/Rg). Voltage follower: output feeds the inverting input and ideal gain is one.",
            "A comparator compares two voltages and switches its output state. A dedicated comparator is usually preferable for robust threshold switching."
        )),
        LessonConcept("Real-device limits", listOf(
            "Check supply range, input common-mode range, output swing, gain-bandwidth product, slew rate, offset, load and stability.",
            "A single-supply op-amp is not automatically rail-to-rail. The standard LM358 does not reach the positive supply rail at its output.",
            "Identify package pins from the exact manufacturer datasheet and bypass the supply close to the IC."
        ))
    ),
    callout = "Do not treat a basic op-amp comparator experiment as a precision or safety alarm. For robust switching, use a suitable comparator and design hysteresis.",
    glossary = listOf(LessonTerm("Inverting input", "The input marked −."), LessonTerm("Non-inverting input", "The input marked +."), LessonTerm("Negative feedback", "Feeding part of the output back in a way that reduces the input difference."), LessonTerm("Common-mode range", "The input-voltage range in which the device operates as specified."), LessonTerm("Slew rate", "The maximum rate of change of output voltage.")),
    experimentHeading = "Op-amp gain workbench",
    experimentIntro = "Select an inverting or non-inverting amplifier and adjust feedback resistors and input voltage.",
    modelCaveat = "Ideal gain equations with a user-selected output limit. Real op-amps have asymmetric output swing, input range, bandwidth, offset and load limits.",
    experimentPrompts = listOf("Set Rf = 10 kΩ and Rg = 10 kΩ in non-inverting mode. What is the ideal gain?", "Why does the output stop increasing when it reaches the selected limit?", "Why must input common-mode range be checked?"),
    buildHeading = "Build a low-voltage LM358 non-inverting amplifier",
    buildIntro = "Use one LM358 channel, a 5 V supply and a conservative input voltage.",
    components = listOf("LM358 with exact datasheet", "5 V regulated supply", "100 nF bypass capacitor", "10 kΩ feedback resistor Rf and 10 kΩ resistor Rg", "10 kΩ input potentiometer and 10 kΩ feed resistor", "Breadboard, multimeter and jumper wires"),
    safetyNote = "Keep the activity at low voltage. Check the package notch/pinout. Do not expect the output to reach +5 V. Disconnect power before changing wiring.",
    wiring = listOf(LessonWire("LM358 pin 8", "+5 V; pin 4 to GND"), LessonWire("Bypass capacitor", "100 nF close between pins 8 and 4"), LessonWire("Input divider wiper", "To non-inverting input pin 5"), LessonWire("Feedback Rf", "10 kΩ from output pin 7 to inverting input pin 6"), LessonWire("Rg", "10 kΩ from pin 6 to GND")),
    wiringNote = "Measure input at pin 5 and output at pin 7 relative to GND. Compare with Vout ≈ 2 × Vin while the output remains within device limits.",
    observations = listOf("With equal Rf and Rg, ideal non-inverting gain is 2.", "A 0.6 V input predicts about 1.2 V output in the ideal model.", "Output clipping indicates a device or supply limit, not a failure of the gain equation."),
    troubleshooting = listOf(LessonTrouble("Output stuck near a rail", "Check feedback wiring, supply pins, input range and whether the requested output exceeds the device swing."), LessonTrouble("Output is noisy", "Check bypass capacitor placement, grounding and input wiring."), LessonTrouble("Gain is wrong", "Verify resistor values and the exact op-amp pinout.")),
    quiz = LessonQuiz("Op-amp feedback check", "Apply the non-inverting gain equation.", "If Rf = 10 kΩ and Rg = 10 kΩ, ideal non-inverting gain is:", listOf("1", "2", "10"), 1, "Correct. Av = 1 + Rf/Rg = 2.", "Not quite. Av = 1 + 10k/10k = 2.")
)

private val timer555Lesson = NativeLessonContent(
    moduleLabel = "MODULE 10", title = "The 555 Timer: Timing, Oscillators and Control", timeText = "About 55–65 minutes",
    learnHeading = "A timer IC with comparators and memory",
    learnIntro = "The classic 555 combines two comparators, a reference divider, an SR latch, an output driver and a discharge transistor. The latch remembers the output state between threshold crossings.",
    concepts = listOf(
        LessonConcept("Know the important pins", listOf(
            "Pin 1 GND, pin 2 TRIG, pin 3 OUT, pin 4 RESET, pin 5 CONT, pin 6 THRES, pin 7 DISCH and pin 8 VCC.",
            "A trigger below about one-third of VCC sets the latch. A threshold above about two-thirds of VCC resets it. Actual behaviour varies by device and conditions.",
            "Hold RESET high when unused and commonly bypass CONT to GND with 10 nF. Follow the selected manufacturer's datasheet."
        )),
        LessonConcept("Astable oscillator", listOf(
            "In astable mode, a capacitor charges through RA + RB and discharges through RB, creating a repeating pulse train.",
            "tHIGH ≈ 0.693(RA + RB)C; tLOW ≈ 0.693RBC; f ≈ 1.44/((RA + 2RB)C).",
            "The standard two-resistor astable duty cycle is above 50%. Component tolerances and the selected timer affect actual timing."
        )),
        LessonConcept("Monostable, bistable and other uses", listOf(
            "Monostable mode creates one timed pulse after a trigger. Its approximate pulse duration is t ≈ 1.1RC.",
            "Bistable mode can remember a set/reset state. Joined trigger and threshold inputs can create Schmitt-trigger action with hysteresis.",
            "The 555 can support delay, debounce, tone, pulse-width modulation and missing-pulse detection when the surrounding circuit is designed correctly."
        ))
    ),
    callout = "Do not connect a motor or relay coil directly to a 555 output as a beginner exercise. Use a correctly rated transistor/driver, separate suitable supply and flyback protection where required.",
    glossary = listOf(LessonTerm("Astable", "A mode with no stable resting output state; it oscillates."), LessonTerm("Monostable", "A one-shot circuit with one stable state."), LessonTerm("Bistable", "A circuit that can remain in either of two states."), LessonTerm("Duty cycle", "The fraction of each cycle that the output is HIGH."), LessonTerm("Hysteresis", "Different switching thresholds for rising and falling input.")),
    experimentHeading = "555 astable timing calculator",
    experimentIntro = "Adjust RA, RB and capacitance to see the predicted frequency, high time, low time and duty cycle.",
    modelCaveat = "Ideal timing equations for the standard bipolar 555 astable circuit. Real timing varies with component tolerance, supply, timer variant and loading.",
    experimentPrompts = listOf("Use RA = 10 kΩ, RB = 47 kΩ and C = 10 µF. Estimate the frequency.", "What happens to frequency when capacitance increases?", "Why is the standard two-resistor astable duty cycle above 50%?"),
    buildHeading = "Build a low-voltage LED flasher",
    buildIntro = "Use a 555 timer, two resistors and an electrolytic timing capacitor.",
    components = listOf("NE555 or compatible timer with datasheet", "RA = 10 kΩ and RB = 47 kΩ", "10 µF electrolytic capacitor rated at least 10 V", "10 nF control-pin capacitor and 100 nF supply bypass", "LED with 1 kΩ series resistor", "5 V current-limited supply and breadboard"),
    safetyNote = "Use a low-voltage current-limited supply. Confirm capacitor polarity and pin numbering before powering. Disconnect power before changing wiring.",
    wiring = listOf(LessonWire("Pins 1 and 8", "Pin 1 to GND; pin 8 to +5 V"), LessonWire("Pin 4 RESET", "To +5 V"), LessonWire("Pins 2 and 6", "Join together at timing-capacitor node"), LessonWire("RA and RB", "RA from +5 V to pin 7; RB from pin 7 to pins 2/6"), LessonWire("Timing capacitor", "Positive to pins 2/6; negative to GND"), LessonWire("Pin 5", "10 nF to GND; add 100 nF across supply pins")),
    wiringNote = "Connect pin 3 to the LED through its 1 kΩ series resistor. Keep the LED current within the timer's output rating.",
    observations = listOf("The LED flashes as the output switches.", "The timing capacitor rises towards about two-thirds VCC and falls towards one-third VCC.", "The capacitor charges through RA + RB but discharges through RB."),
    troubleshooting = listOf(LessonTrouble("No oscillation", "Check pins 2 and 6 are joined, pin 4 is high, timing capacitor polarity and the supply."), LessonTrouble("Timing differs from estimate", "Check resistor/capacitor values, electrolytic tolerance and the exact 555 variant."), LessonTrouble("Timer or LED gets hot", "Disconnect and check output load, supply polarity and series LED resistor.")),
    quiz = LessonQuiz("555 timer check", "Recall the standard astable timing relationship.", "In a standard two-resistor 555 astable, the capacitor charges through:", listOf("RB only", "RA + RB", "RA only"), 1, "Correct. Charging uses RA + RB; discharging uses RB.", "Not quite. The capacitor charges through RA and RB in series.")
)

@Composable
fun NativeAdvancedLessonScreen(padding: androidx.compose.foundation.layout.PaddingValues, lessonNumber: Int, onBack: () -> Unit) {
    val content = when (lessonNumber) {
        6 -> capacitorLesson
        7 -> inductorLesson
        8 -> transistorLesson
        9 -> opAmpLesson
        10 -> timer555Lesson
        else -> return
    }
    NativeLessonScreen(padding = padding, content = content, onBack = onBack, experiment = { AdvancedLessonExperiment(lessonNumber) })
}

@Composable
private fun ColumnScope.AdvancedLessonExperiment(number: Int) {
    when (number) {
        6 -> CapacitorExperiment()
        7 -> InductorExperiment()
        8 -> TransistorExperiment()
        9 -> OpAmpExperiment()
        10 -> Timer555Experiment()
    }
}

@Composable
private fun CapacitorExperiment() {
    var resistance by remember { mutableStateOf(10f) }
    var capacitance by remember { mutableStateOf(100f) }
    var elapsed by remember { mutableStateOf(1f) }
    var mode by remember { mutableStateOf("Charge") }
    val tau = resistance * capacitance / 1000f
    val ratio = (elapsed / tau.coerceAtLeast(0.001f))
    val fraction = if (mode == "Charge") 1f - exp(-ratio) else exp(-ratio)
    val voltage = 5f * fraction
    ModelSlider("Resistance", "${resistance.roundToInt()} kΩ", resistance, 1f..100f) { resistance = it }
    ModelSlider("Capacitance", "${capacitance.roundToInt()} µF", capacitance, 10f..1000f) { capacitance = it }
    ModelSlider("Elapsed time", "${"%.2f".format(elapsed)} s", elapsed, 0.05f..10f) { elapsed = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = mode == "Charge", onClick = { mode = "Charge" }, label = { Text("Charging") })
        FilterChip(selected = mode == "Discharge", onClick = { mode = "Discharge" }, label = { Text("Discharging") })
    }
    ModelMeter("Time constant", "${"%.2f".format(tau)} s")
    ModelMeter("Capacitor voltage", "${"%.2f".format(voltage)} V")
    ModelMeter("Voltage fraction", "${"%.1f".format(fraction * 100f)}%")
    LinearProgressIndicator(progress = { fraction.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = ToolTeal)
    Text("Stored charge: ${"%.1f".format(capacitance * voltage)} µC  •  Stored energy: ${"%.2f".format(0.5f * capacitance * 1e-6f * voltage * voltage * 1000f)} mJ", color = ToolMuted, fontSize = 12.sp)
    TextButton(onClick = { resistance = 10f; capacitance = 100f; elapsed = 1f; mode = "Charge" }) { Text("Reset model") }
}

@Composable
private fun InductorExperiment() {
    var voltage by remember { mutableStateOf(5f) }
    var resistance by remember { mutableStateOf(100f) }
    var inductance by remember { mutableStateOf(100f) }
    var elapsedTau by remember { mutableStateOf(1f) }
    val tauMs = inductance / resistance
    val finalMa = voltage / resistance * 1000f
    val current = finalMa * (1f - exp(-elapsedTau))
    ModelSlider("Supply voltage", "${"%.1f".format(voltage)} V", voltage, 1f..12f) { voltage = it }
    ModelSlider("Series resistance", "${resistance.roundToInt()} Ω", resistance, 20f..500f) { resistance = it }
    ModelSlider("Inductance", "${inductance.roundToInt()} mH", inductance, 10f..1000f) { inductance = it }
    ModelSlider("Elapsed time", "${"%.1f".format(elapsedTau)} τ", elapsedTau, 0.1f..5f) { elapsedTau = it }
    ModelMeter("Time constant", "${"%.2f".format(tauMs)} ms")
    ModelMeter("Final ideal current", "${"%.1f".format(finalMa)} mA")
    ModelMeter("Current now", "${"%.1f".format(current)} mA")
    LinearProgressIndicator(progress = { (current / finalMa.coerceAtLeast(0.001f)).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = ToolTeal)
    Text("At 1τ, current reaches about 63.2% of its final value. At 5τ, it is above 99%.", color = ToolMuted, fontSize = 12.sp)
    TextButton(onClick = { voltage = 5f; resistance = 100f; inductance = 100f; elapsedTau = 1f }) { Text("Reset model") }
}

@Composable
private fun TransistorExperiment() {
    var device by remember { mutableStateOf("MOSFET") }
    var control by remember { mutableStateOf(true) }
    var loadMa by remember { mutableStateOf(250f) }
    var duty by remember { mutableStateOf(70f) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = device == "MOSFET", onClick = { device = "MOSFET" }, label = { Text("MOSFET") })
        FilterChip(selected = device == "BJT", onClick = { device = "BJT" }, label = { Text("BJT") })
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = control, onClick = { control = true }, label = { Text("Control ON") })
        FilterChip(selected = !control, onClick = { control = false }, label = { Text("Control OFF") })
    }
    ModelSlider("Requested load current", "${loadMa.roundToInt()} mA", loadMa, 50f..1000f) { loadMa = it }
    ModelSlider("PWM duty cycle", "${duty.roundToInt()}%", duty, 0f..100f) { duty = it }
    val on = control && duty > 0f
    ModelMeter("Switch state", if (on) "Conducting" else "OFF")
    ModelMeter("Average model current", "${"%.0f".format(if (on) loadMa * duty / 100f else 0f)} mA")
    Text(if (!control) "Control LOW: the switch is off and the load current is zero." else if (on) "Control HIGH: the switch conducts. The load supply, not the microcontroller pin, provides the load current." else "PWM duty is zero, so average load current is zero.", color = ToolMuted, fontSize = 12.sp)
    Text("Device selection must be based on datasheet ratings, drive voltage, thermal limits and the real load's startup/stall current.", color = ToolInk, fontSize = 12.sp)
    TextButton(onClick = { device = "MOSFET"; control = true; loadMa = 250f; duty = 70f }) { Text("Reset model") }
}

@Composable
private fun OpAmpExperiment() {
    var mode by remember { mutableStateOf("Non-inverting") }
    var rf by remember { mutableStateOf(10f) }
    var rg by remember { mutableStateOf(10f) }
    var input by remember { mutableStateOf(0.6f) }
    var limit by remember { mutableStateOf(4f) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = mode == "Non-inverting", onClick = { mode = "Non-inverting" }, label = { Text("Non-inverting") })
        FilterChip(selected = mode == "Inverting", onClick = { mode = "Inverting" }, label = { Text("Inverting") })
    }
    ModelSlider("Feedback Rf", "${"%.1f".format(rf)} kΩ", rf, 1f..100f) { rf = it }
    ModelSlider(if (mode == "Non-inverting") "Rg to ground" else "Input Rin", "${"%.1f".format(rg)} kΩ", rg, 1f..100f) { rg = it }
    ModelSlider("Input voltage", "${"%.2f".format(input)} V", input, 0f..2.5f) { input = it }
    ModelSlider("Illustrative output limit", "${"%.1f".format(limit)} V", limit, 1f..5f) { limit = it }
    val gain = if (mode == "Non-inverting") 1f + rf / rg else -rf / rg
    val ideal = input * gain
    val actual = ideal.coerceIn(0f, limit)
    ModelMeter("Ideal gain", "${"%.2f".format(gain)}")
    ModelMeter("Ideal output", "${"%.2f".format(ideal)} V")
    ModelMeter("Limited output", "${"%.2f".format(actual)} V")
    Text(if (ideal > limit) "The ideal output exceeds the selected positive limit, so the model clips." else "The output is within the illustrative limit. Real device input range and output swing still apply.", color = ToolMuted, fontSize = 12.sp)
    TextButton(onClick = { mode = "Non-inverting"; rf = 10f; rg = 10f; input = 0.6f; limit = 4f }) { Text("Reset model") }
}

@Composable
private fun Timer555Experiment() {
    var ra by remember { mutableStateOf(10f) }
    var rb by remember { mutableStateOf(47f) }
    var cap by remember { mutableStateOf(10f) }
    val high = 0.693f * (ra + rb) * cap / 1000f
    val low = 0.693f * rb * cap / 1000f
    val period = high + low
    val frequency = 1f / period.coerceAtLeast(0.0001f)
    ModelSlider("RA", "${ra.roundToInt()} kΩ", ra, 1f..100f) { ra = it }
    ModelSlider("RB", "${rb.roundToInt()} kΩ", rb, 1f..100f) { rb = it }
    ModelSlider("Timing capacitor", "${cap.roundToInt()} µF", cap, 1f..100f) { cap = it }
    ModelMeter("Frequency", "${"%.2f".format(frequency)} Hz")
    ModelMeter("HIGH / LOW", "${"%.3f".format(high)} s / ${"%.3f".format(low)} s")
    ModelMeter("Duty cycle", "${"%.1f".format(high / period * 100f)}%")
    Row(Modifier.fillMaxWidth().background(Color(0xFFE5F7F2), RoundedCornerShape(10.dp)).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Column(Modifier.weight(high / period), modifier = Modifier.background(ToolTeal, RoundedCornerShape(5.dp)).padding(6.dp)) { Text("HIGH", color = Color.White, fontSize = 10.sp) }
        Column(Modifier.weight(low / period), modifier = Modifier.background(Color(0xFF9ABBB3), RoundedCornerShape(5.dp)).padding(6.dp)) { Text("LOW", color = ToolInk, fontSize = 10.sp) }
    }
    Text("The capacitor charges through RA + RB and discharges through RB. The equations are ideal estimates.", color = ToolMuted, fontSize = 12.sp)
    TextButton(onClick = { ra = 10f; rb = 47f; cap = 10f }) { Text("Reset model") }
}

@Composable
private fun ModelSlider(label: String, valueLabel: String, value: Float, range: ClosedFloatingPointRange<Float>, onValue: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = ToolInk, fontSize = 12.sp)
            Text(valueLabel, color = ToolTeal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = value, onValueChange = onValue, valueRange = range)
    }
}

@Composable
private fun ModelMeter(label: String, value: String) {
    Row(Modifier.fillMaxWidth().background(Color(0xFFF0F7F5), RoundedCornerShape(9.dp)).padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = ToolMuted, fontSize = 12.sp)
        Text(value, color = ToolInk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}
